package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * description: 请求数据解密过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class RequestDataDecryptApiFilter implements ApiFilter, Ordered {

    private final ApiDataDecryptExecutor apiDataDecryptExecutor;

    public RequestDataDecryptApiFilter(ApiDataDecryptExecutor apiDataDecryptExecutor) {
        this.apiDataDecryptExecutor = apiDataDecryptExecutor;
    }

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
            // 获取请求上下文数据
            ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
            RequestDataParam requestDataParam = exchange.getRequestDataParam();
            String param = requestDataParam.getParam();
            ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
            Api api = applicationApiData.getApi();

            // 构建请求数据对象
            Request request = new Request();

            // 根据配置进行数据解密
            String decryptBody = apiDataDecryptExecutor.decryptData(api.getRequestIsEncrypted(), applicationApiData.getApplicationData(), param);

            // 设置解密后的请求体并继续过滤器链
            RequestBodyData bodyData = RequestBodyDataResolver.normalizeBody(decryptBody, SchemaFieldTypeEnum.STRING);
            request.setBody(bodyData);
            exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);

        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER.getOrder();
    }
}
