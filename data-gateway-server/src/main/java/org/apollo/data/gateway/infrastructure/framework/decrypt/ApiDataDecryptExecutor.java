package org.apollo.data.gateway.infrastructure.framework.decrypt;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.ArgumentException;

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
     * @param encryptStatus   是否是加密数据：0-否，1-是
     * @param applicationData 应用数据信息
     * @param encryptedParam  加密的请求参数
     * @return 解密后的请求体
     */
    public static String decryptData(boolean encryptStatus, ApplicationData applicationData, String encryptedParam) {
        if (!encryptStatus) {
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
                // 验证RSA解密所需参数（解密使用私钥）
                ArgumentAssert.notEmpty(applicationData.getPrivateKey(), "RSA私钥不能为空");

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
     * 根据API配置加密数据
     *
     * @param applicationData 应用数据信息
     * @param data            待加密的数据
     * @return 加密后的数据
     */
    public static String encryptData(ApplicationData applicationData, Object data) {
        if (ObjectUtils.isEmpty(data)) {
            return null;
        }
        String cryptoType = applicationData.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);

        // 验证加密类型
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");

        // 根据加密类型选择加密算法
        switch (encryptTypeEnum) {
            case SM4:
                // 验证SM4加密所需参数
                ArgumentAssert.notEmpty(applicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoIv(), "加密向量不能为空");

                // 执行SM4加密
                Sm4EncryptAlgorithm sm4EncryptAlgorithm = new Sm4EncryptAlgorithm();
                return sm4EncryptAlgorithm.encrypt(
                        data,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey()
                );

            case RSA:
                // 验证RSA加密所需参数（加密使用公钥）
                ArgumentAssert.notEmpty(applicationData.getPublicKey(), "RSA公钥不能为空");

                // 执行RSA加密
                RSAEncryptAlgorithm rsaEncryptAlgorithm = new RSAEncryptAlgorithm();
                return rsaEncryptAlgorithm.encrypt(
                        data,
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
