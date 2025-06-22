package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ArgumentException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class RequestDataDecryptApiFilter implements ApiFilter, Ordered {

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 获取请求上下文数据
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String param = requestDataParam.getParam();
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        Api api = applicationApiData.getApi();

        // 构建请求数据对象
        RequestData requestData = new RequestData();
        RequestBodyData bodyData = new RequestBodyData();

        // 根据配置进行数据解密
        String decryptBody = decryptRequestBody(api, applicationApiData, param);

        // 设置解密后的请求体并继续过滤器链
        bodyData.setBody(decryptBody);
        requestData.setBody(bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);

        return chain.filter(exchange);
    }

    /**
     * 根据API配置解密请求体
     *
     * @param api                API配置信息
     * @param applicationApiData 应用API数据
     * @param encryptedParam     加密的请求参数
     * @return 解密后的请求体
     */
    private String decryptRequestBody(Api api, ApplicationAPIData applicationApiData, String encryptedParam) {
        if (!api.getIsDecode()) {
            return encryptedParam;
        }

        ApplicationData applicationData = applicationApiData.getApplicationData();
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

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 1;
    }
}
