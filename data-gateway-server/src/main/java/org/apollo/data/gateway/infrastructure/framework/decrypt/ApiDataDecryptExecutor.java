package org.apollo.data.gateway.infrastructure.framework.decrypt;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.encrypt.CryptoContext;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithmFactory;
import org.springframework.stereotype.Component;

/**
 * description: API数据解密执行器
 *
 * @author zhouxinlei
 * @since 2025-07-08 15:53:24
 */
@Component
public class ApiDataDecryptExecutor {

    private final EncryptAlgorithmFactory algorithmFactory;

    public ApiDataDecryptExecutor(EncryptAlgorithmFactory algorithmFactory) {
        this.algorithmFactory = algorithmFactory;
    }

    /**
     * 根据API配置解密数据
     *
     * @param encryptStatus   是否是加密数据：0-否，1-是
     * @param applicationData 应用数据信息
     * @param encryptedParam  加密的请求参数
     * @return 解密后的请求体
     */
    public String decryptData(boolean encryptStatus, ApplicationData applicationData, String encryptedParam) {
        if (!encryptStatus) {
            return encryptedParam;
        }
        if (StringUtils.isEmpty(encryptedParam)) {
            return null;
        }
        CryptoContext context = CryptoContext.from(applicationData);
        EncryptAlgorithm<String> algorithm = algorithmFactory.getAlgorithm(applicationData.getCryptoType());
        algorithm.validateForDecrypt(context);
        return algorithm.decrypt(encryptedParam, context);
    }

    /**
     * 根据API配置加密数据
     *
     * @param applicationData 应用数据信息
     * @param data            待加密的数据
     * @return 加密后的数据
     */
    public String encryptData(ApplicationData applicationData, Object data) {
        if (ObjectUtils.isEmpty(data)) {
            return null;
        }
        CryptoContext context = CryptoContext.from(applicationData);
        EncryptAlgorithm<String> algorithm = algorithmFactory.getAlgorithm(applicationData.getCryptoType());
        algorithm.validateForEncrypt(context);
        return algorithm.encrypt(data, context);
    }
}
