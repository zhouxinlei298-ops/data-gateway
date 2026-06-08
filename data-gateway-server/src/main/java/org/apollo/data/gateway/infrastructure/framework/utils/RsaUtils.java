package org.apollo.data.gateway.infrastructure.framework.utils;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.asymmetric.Sign;
import cn.hutool.crypto.asymmetric.SignAlgorithm;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * RSA签名与验签工具类。
 * <p>
 * 提供基于SHA256withRSA算法的签名生成和签名验证能力，用于API请求的数字签名校验。
 * 签名流程：将请求参数按字母升序拼接后去除连接符，再通过私钥生成签名。
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:02:52
 */
public class RsaUtils {

    /**
     * 生成签名sign参数数据
     * <p>
     * 将请求参数按字母升序拼接为key=value形式，去除连接符后再追加密钥secret
     *
     * @param params 请求参数Map，注意参数中不能包含sign本身
     * @param secret 密钥，可为null
     * @return 拼接后的待签名字符串
     */
    private static String generateSignData(Map<String, Object> params, String secret) {
        // 第1步: 将所有参数（注意是所有参数，包括appKey,timestamp,nonce），除去sign本身,拼接成字符串
        String mapToString = SortUtils.mapToString(params, "&", "=");
        // 第2步: 将参数名和值的拼接
        String signData = mapToString.replaceAll("&", "").replaceAll("=", "");
        System.out.println(signData);
        // 第2步: 在上面拼接得到的字符串前加上密钥secret
        return signData + secret;
    }


    /**
     * 生成签名(RSA)
     * 使用私钥加密，公钥解密.用于让所有公钥所有者验证私钥所有者的身份并且用来防止私钥所有者发布的内容被篡改，但是不用来保证内容不被他人获得。
     *
     * @param params     请求参数
     * @param privateKey 私钥
     * @return String
     */
    public static String generateRsaSign(Map<String, Object> params, String privateKey) {
        //签名规则
        Sign sign = SecureUtil.sign(SignAlgorithm.SHA256withRSA, privateKey, null);
        String signData = generateSignData(params, null);
        byte[] data = Convert.toStr(signData).getBytes();
        //签名
        byte[] signed = sign.sign(data);
        return java.util.Base64.getEncoder().encodeToString(signed);
    }

    /**
     * 验签(RSA)
     *
     * @param params    请求参数
     * @param signData  sign 签名
     * @param publicKey publicKey RSA公钥
     * @return boolean
     */
    public static Boolean verifyRsaSign(Map<String, Object> params, String signData, String publicKey) {
        //签名规则
        Sign sign = SecureUtil.sign(SignAlgorithm.SHA256withRSA, null, publicKey);
        //参数值
        String param = generateSignData(params, null);
        //将String转换为byte
        byte[] data = Convert.toStr(param).getBytes();
        //验证签名
        //返回
        return sign.verify(data, Base64.getDecoder().decode(signData));
    }

}
