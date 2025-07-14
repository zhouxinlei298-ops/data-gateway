package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.support.ArgumentAssert;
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
        String decryptBody = ApiDataDecryptExecutor.decryptData(api.getRequestIsEncrypted(), applicationApiData.getApplicationData(), param);

        // 设置解密后的请求体并继续过滤器链
        bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
        bodyData.setBody(decryptBody);
        requestData.setBody(bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);

        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 1;
    }
}
