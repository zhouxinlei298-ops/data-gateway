package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.lang.Opt;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.ArgumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * description: 请求数据映射过滤器
 * <p>
 * 责任：应用 Schema 定义验证和转换请求数据
 * <p>
 * 主要功能：
 * <ul>
 *   <li>获取并验证API请求数据</li>
 *   <li>根据Schema定义解析JSON请求数据</li>
   *   <li>应用Schema定义验证和转换请求数据</li>
 *   <li>将处理后的数据存入上下文供后续过滤器使用</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class RequestDataMappingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> applySchemaValidationAndConversion(exchange))
                .then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 应用Schema验证和转换请求数据
     *
     * @param exchange 请求上下文
     */
    private void applySchemaValidationAndConversion(ServerApiDataExchange exchange) {
        // 获取并验证请求数据
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        ArgumentAssert.notNull(request, "API请求体数据不能为空");

        // 获取请求体和Schema定义
        RequestBodyData requestBodyData = request.getBody();
        ArgumentAssert.notNull(requestBodyData, "请求体不能为空");

        String requestDataSchemaDefinition = Opt.ofNullable(applicationApiData)
                .map(ApplicationAPIData::getApi)
                .map(Api::getRequestDataDefinition)
                .orElse("");

        // 解析JSON并存储原始数据
        Map<String, Object> data = parseRequestBody(requestBodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, data);

        // 应用Schema验证和转换
        RequestBodyData processedBodyData = processRequestBody(requestDataSchemaDefinition, data);
        request.setBody(processedBodyData);

        // 更新请求数据并继续过滤器链
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
    }

    /**
     * 解析请求体JSON字符串为Map
     *
     * @param requestBodyData 请求Body数据
     * @return Map<String, Object>
     */
    private Map<String, Object> parseRequestBody(RequestBodyData requestBodyData) {
        try {
            return RequestBodyDataResolver.convertBodyToMap(requestBodyData);
        } catch (Exception e) {
            throw new ArgumentException("请求体JSON解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 处理请求体数据，应用Schema定义并验证
     *
     * @param requestDataSchemaDefinition 请求数据Schema定义
     * @param data                  请求数据
     * @return RequestBodyData
     */
    private RequestBodyData processRequestBody(String requestDataSchemaDefinition, Map<String, Object> data) {
        RequestBodyData bodyData = dataSchemaDefinitionResolver.resolver2RequestData(requestDataSchemaDefinition, data);
        ArgumentAssert.notNull(bodyData, "处理后的请求体不能为空");
        Object body = bodyData.getBody();
        ArgumentAssert.notNull(body, "处理后的请求体不能为空");
        return bodyData;
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_DATA_MAPPING_FILTER.getOrder();
    }
}
