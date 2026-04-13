package org.apollo.data.gateway.infrastructure.framework.encrypt;

import cn.hutool.crypto.SecureUtil;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import com.github.sparkzxl.core.json.JsonUtils;

import java.nio.charset.StandardCharsets;

/**
 * description: RSA加密算法实现
 * 使用公钥加密，私钥解密
 *
 * @author zhouxinlei
 * @since 2022-11-25 11:16:12
 */
public class RSAEncryptAlgorithm implements EncryptAlgorithm<String> {

    @Override
    public <E> String encrypt(E data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        RSA rsa = SecureUtil.rsa(null, publicKey);
        String dataStr;
        if (data instanceof String) {
            dataStr = (String) data;
        } else {
            dataStr = JsonUtils.getJson().toJson(data);
        }
        // 使用公钥加密
        byte[] encrypt = rsa.encrypt(dataStr.getBytes(StandardCharsets.UTF_8), KeyType.PublicKey);
        return java.util.Base64.getEncoder().encodeToString(encrypt);
    }

    @Override
    public String decrypt(String data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        RSA rsa = SecureUtil.rsa(privateKey, null);
        byte[] dataBytes = java.util.Base64.getDecoder().decode(data);
        // 使用私钥解密
        byte[] decrypt = rsa.decrypt(dataBytes, KeyType.PrivateKey);
        return new String(decrypt, StandardCharsets.UTF_8);
    }

    @Override
    public String unionId() {
        return EncryptTypeEnum.RSA.getCode();
    }
}
