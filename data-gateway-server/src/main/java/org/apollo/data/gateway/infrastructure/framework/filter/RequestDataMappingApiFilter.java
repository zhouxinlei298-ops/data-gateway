package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.lang.Opt;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestData;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * description: 应用请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class RequestDataMappingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 获取并验证请求数据
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        RequestData requestData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(requestData, "API请求数据不能为空");

        // 获取请求体和Schema定义
        RequestBodyData requestBodyData = requestData.getBody();
        ArgumentAssert.notNull(requestBodyData, "请求体不能为空");

        String requestDataSchemaDefinition = Opt.ofNullable(applicationApiData)
                .map(ApplicationAPIData::getApi)
                .map(Api::getRequestDataSchemaDefinition)
                .orElse("");

        ArgumentAssert.notEmpty(requestDataSchemaDefinition, "请求Schema定义不能为空");

        // 解析JSON并存储原始数据
        Map<String, Object> data = parseRequestBody(requestBodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, data);

        // 应用Schema验证和转换
        RequestBodyData processedBodyData = processRequestBody(requestDataSchemaDefinition, data);
        requestData.setBody(processedBodyData);

        // 更新请求数据并继续过滤器链
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);
        return chain.filter(exchange);
    }

    /**
     * 解析请求体JSON字符串为Map
     *
     * @param requestBodyData 请求Body数据
     * @return Map<String, Object>
     */
    private Map<String, Object> parseRequestBody(RequestBodyData requestBodyData) {
        try {
            return JsonUtils.getJson().toMap(requestBodyData.getBody(), Object.class);
        } catch (Exception e) {
            throw new ArgumentException("请求体JSON解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理请求体数据，应用Schema定义并验证
     *
     * @param requestDataSchemaDefinition Schema定义
     * @param data                        请求数据
     * @return RequestBodyData
     */
    private RequestBodyData processRequestBody(String requestDataSchemaDefinition, Map<String, Object> data) {
        RequestBodyData bodyData = dataSchemaDefinitionResolver.resolver2RequestData(requestDataSchemaDefinition, data);
        Object body = bodyData.getBody();
        ArgumentAssert.notNull(body, "处理后的请求体不能为空");
        return bodyData;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 2;
    }
}
