package org.apollo.data.gateway.infrastructure.framework.encrypt;

import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.utils.Sm4Util;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentException;

/**
 * description: SM4国密加密算法实现
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:07:23
 */
@Slf4j
public class Sm4EncryptAlgorithm implements EncryptAlgorithm<String> {

    @Override
    public <E> String encrypt(E data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        String jsonData;
        if (data instanceof String) {
            jsonData = (String) data;
        }else {
            jsonData = JsonUtils.getJson().toJson(data);
        }
        log.debug("SM4加密原始数据： {}", jsonData);
        System.out.println("SM4加密原始数据： " + jsonData);
        String encrypt;
        try {
            encrypt = Sm4Util.encryptToBase64String(algorithmName, cryptoKey.getBytes(), cryptoIv.getBytes(), jsonData.getBytes());
            log.debug("SM4加密数据密文： {}", encrypt);
        } catch (Exception e) {
            throw new ArgumentException("解密失败:" + e.getMessage());
        }
        return encrypt;
    }

    @Override
    public String decrypt(String data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        String result;
        try {
            byte[] decryptData = Sm4Util.decryptFromBase64String(algorithmName, cryptoKey.getBytes(), cryptoIv.getBytes(), data);
            result = new String(decryptData);
        } catch (Exception e) {
            throw new ArgumentException("解密失败：" + e.getMessage());
        }
        return result;
    }

    @Override
    public String unionId() {
        return EncryptTypeEnum.SM4.getCode();
    }

}
