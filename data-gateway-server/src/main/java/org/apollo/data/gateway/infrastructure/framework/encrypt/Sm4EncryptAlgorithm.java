package org.apollo.data.gateway.infrastructure.framework.encrypt;

import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.utils.Sm4Util;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.stereotype.Component;

/**
 * description: SM4国密加密算法实现
 *
 * @author zhouxinlei
 * @since 2025-06-11 14:07:23
 */
@Slf4j
@Component
public class Sm4EncryptAlgorithm implements EncryptAlgorithm<String> {

    @Override
    public <E> String encrypt(E data, CryptoContext context) {
        String jsonData;
        if (data instanceof String) {
            jsonData = (String) data;
        } else {
            jsonData = JsonUtils.getJson().toJson(data);
        }
        log.debug("SM4加密原始数据： {}", jsonData);
        String encrypt;
        try {
            encrypt = Sm4Util.encryptToBase64String(
                    context.getAlgorithmName(),
                    context.getCryptoKey().getBytes(),
                    context.getCryptoIv().getBytes(),
                    jsonData.getBytes());
            log.debug("SM4加密数据密文： {}", encrypt);
        } catch (Exception e) {
            throw new ArgumentException("加密失败:" + e.getMessage());
        }
        return encrypt;
    }

    @Override
    public String decrypt(String data, CryptoContext context) {
        String result;
        try {
            byte[] decryptData = Sm4Util.decryptFromBase64String(
                    context.getAlgorithmName(),
                    context.getCryptoKey().getBytes(),
                    context.getCryptoIv().getBytes(),
                    data);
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

    @Override
    public void validateForEncrypt(CryptoContext context) {
        ArgumentAssert.notEmpty(context.getAlgorithmName(), "加密算法名称不能为空");
        ArgumentAssert.notEmpty(context.getCryptoKey(), "加密key不能为空");
        ArgumentAssert.notEmpty(context.getCryptoIv(), "加密向量不能为空");
    }

    @Override
    public void validateForDecrypt(CryptoContext context) {
        ArgumentAssert.notEmpty(context.getAlgorithmName(), "加密算法名称不能为空");
        ArgumentAssert.notEmpty(context.getCryptoKey(), "加密key不能为空");
        ArgumentAssert.notEmpty(context.getCryptoIv(), "加密向量不能为空");
    }
}
