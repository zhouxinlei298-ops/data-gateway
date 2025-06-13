package org.apollo.data.gateway.infrastructure.framework.encrypt;


import org.apollo.data.gateway.infrastructure.framework.utils.RsaUtils;
import org.phoenix.core.json.JsonUtils;

import java.util.Map;

/**
 * description: RSA签名算法实现
 *
 * @author zhouxinlei
 * @since 2022-11-25 11:16:12
 */
public class RSAEncryptAlgorithm implements EncryptAlgorithm<String> {

    @Override
    public <E> String encrypt(E data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        Map<String, Object> paramMap = JsonUtils.getJson().toMap(data);
        return RsaUtils.generateRsaSign(paramMap, privateKey);
    }

    @Override
    public String decrypt(String data, String algorithmName, String cryptoKey, String cryptoIv, String publicKey, String privateKey) {
        return "";
    }

    @Override
    public String unionId() {
        return EncryptTypeEnum.RSA.getCode();
    }
}
