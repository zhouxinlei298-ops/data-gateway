package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.lang.Opt;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestSchema;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestData;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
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
public class ParamMappingRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        ApiRequestSchema apiRequestSchema = applicationApiData.getSchema();
        RequestData requestData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        RequestBodyData requestDataBody = requestData.getBody();
        String schemaDefinition = Opt.ofNullable(apiRequestSchema).map(ApiRequestSchema::getSchemaDefinition).orElse("");
        if (StringUtils.isEmpty(schemaDefinition)) {
            RequestBodyData bodyData = new RequestBodyData();
            bodyData.setBody(requestDataBody.getBody());
            bodyData.setBodyType(FieldTypeEnum.JSON);
            requestData.setBody(bodyData);
            exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);
            return chain.filter(exchange);
        } else {
            Map<String, Object> data = JsonUtils.getJson().toMap(requestDataBody.getBody(), Object.class);
            RequestBodyData bodyData = dataSchemaDefinitionResolver.resolver2RequestData(schemaDefinition, data);
            Object body = bodyData.getBody();
            ArgumentAssert.notNull(body, "请求参数body不能为空");
            bodyData.setBody(body);
            requestData.setBody(bodyData);
            exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, requestData);
            return chain.filter(exchange);
        }
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 2;
    }
}
