package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class ParamDecryptRequestFilter implements RequestFilter, Ordered {

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String param = requestDataParam.getParam();
        Api api = applicationApiData.getApi();
        RequestData requestData = new RequestData();
        RequestBodyData bodyData = new RequestBodyData();
        if (api.getIsDecode()) {
            ApplicationData applicationData = applicationApiData.getApplicationData();
            String cryptoType = applicationData.getCryptoType();
            EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);
            ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");
            String decryptBody = "";
            if (Objects.requireNonNull(encryptTypeEnum) == EncryptTypeEnum.SM4) {
                ArgumentAssert.notEmpty(applicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(applicationData.getCryptoIv(), "加密向量不能为空");
                Sm4EncryptAlgorithm sm4EncryptAlgorithm = new Sm4EncryptAlgorithm();
                decryptBody = sm4EncryptAlgorithm.decrypt(param,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey());
            } else if (encryptTypeEnum == EncryptTypeEnum.RSA) {
                ArgumentAssert.notEmpty(applicationData.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(applicationData.getPrivateKey(), "私钥不能为空");
                RSAEncryptAlgorithm rsaEncryptAlgorithm = new RSAEncryptAlgorithm();
                decryptBody = rsaEncryptAlgorithm.decrypt(param,
                        applicationData.getCryptoAlgorithmName(),
                        applicationData.getCryptoKey(),
                        applicationData.getCryptoIv(),
                        applicationData.getPublicKey(),
                        applicationData.getPrivateKey());
            }
            bodyData.setBody(decryptBody);
        } else {
            bodyData.setBody(param);
        }
        requestData.setBody(bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 1;
    }
}
