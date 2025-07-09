package org.apollo.data.gateway.infrastructure.framework.decrypt;

import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ArgumentException;

/**
 * description: API数据解密执行器
 *
 * @author zhouxinlei
 * @since 2025-07-08 15:53:24
 */
public class ApiDataDecryptExecutor {

    /**
     * 根据API配置解密数据
     *
     * @param isDecode        是否解密：0-否，1-是
     * @param applicationData 应用数据信息
     * @param encryptedParam  加密的请求参数
     * @return 解密后的请求体
     */
    public static String decryptData(boolean isDecode, ApplicationData applicationData, String encryptedParam) {
        if (!isDecode) {
            return encryptedParam;
        }
        if (StringUtils.isEmpty(encryptedParam)) {
            return null;
        }
        String cryptoType = applicationData.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);

        // 验证加密类型
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");

        // 根据加密类型选择解密算法
        switch (encryptTypeEnum) {
            case SM4:
                // 验证SM4加密所需参数
                ArgumentAssert.notEmpty(applicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoIv(), "加密向量不能为空");

                // 执行SM4解密
                Sm4EncryptAlgorithm sm4EncryptAlgorithm = new Sm4EncryptAlgorithm();
                return sm4EncryptAlgorithm.decrypt(
                        encryptedParam,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey()
                );

            case RSA:
                // 验证RSA加密所需参数
                ArgumentAssert.notEmpty(applicationData.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(applicationData.getPrivateKey(), "私钥不能为空");

                // 执行RSA解密
                RSAEncryptAlgorithm rsaEncryptAlgorithm = new RSAEncryptAlgorithm();
                return rsaEncryptAlgorithm.decrypt(
                        encryptedParam,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey()
                );

            default:
                throw new ArgumentException("不支持的解密类型: " + cryptoType);
        }
    }

    /**
     * 根据API配置解密请求体
     *
     * @param isDecode        是否解密：0-否，1-是
     * @param applicationData 应用数据信息
     * @param encryptedParam  加密的请求参数
     * @return 解密后的请求体
     */
    public static String encryptData(boolean isDecode, ApplicationData applicationData, String encryptedParam) {
        if (!isDecode) {
            return encryptedParam;
        }
        if (StringUtils.isEmpty(encryptedParam)) {
            return null;
        }
        String cryptoType = applicationData.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);

        // 验证加密类型
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");

        // 根据加密类型选择解密算法
        switch (encryptTypeEnum) {
            case SM4:
                // 验证SM4加密所需参数
                ArgumentAssert.notEmpty(applicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoIv(), "加密向量不能为空");

                // 执行SM4解密
                Sm4EncryptAlgorithm sm4EncryptAlgorithm = new Sm4EncryptAlgorithm();
                return sm4EncryptAlgorithm.decrypt(
                        encryptedParam,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey()
                );

            case RSA:
                // 验证RSA加密所需参数
                ArgumentAssert.notEmpty(applicationData.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(applicationData.getPrivateKey(), "私钥不能为空");

                // 执行RSA解密
                RSAEncryptAlgorithm rsaEncryptAlgorithm = new RSAEncryptAlgorithm();
                return rsaEncryptAlgorithm.decrypt(
                        encryptedParam,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey()
                );

            default:
                throw new ArgumentException("不支持的加密类型: " + cryptoType);
        }
    }

}
