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
 * 请求数据解密过滤器，链路中第三个执行的过滤器，负责解密加密的请求参数。
 * <p>
 * 该过滤器从 {@link ServerApiDataExchange} 属性上下文中获取前置过滤器
 * ({@link RequestApplicationApiFilter}) 存入的应用API数据，判断API是否配置了请求加密。
 * 若请求需要解密，则通过 {@link ApiDataDecryptExecutor} 对原始加密参数执行解密操作；
 * 解密后的数据经过 {@link RequestBodyDataResolver} 规范化处理为 {@link RequestBodyData}，
 * 封装为 {@link Request} 对象并存入交换上下文，供后续 {@link RequestDataMappingApiFilter} 使用。
 * <p>
 * 由于解密操作为同步CPU密集型任务，本过滤器通过 {@link ApiFilterExecutionSupport#runBlocking}
 * 切换到 {@code boundedElastic} 线程池执行。
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 * @see ApiDataDecryptExecutor
 * @see RequestBodyDataResolver
 * @see org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum#REQUEST_DATA_DECRYPT_FILTER
 */
@Component
public class RequestDataDecryptApiFilter implements ApiFilter, Ordered {

    private final ApiDataDecryptExecutor apiDataDecryptExecutor;

    /**
     * 构造请求数据解密过滤器。
     *
     * @param apiDataDecryptExecutor API数据解密执行器，负责根据加密配置执行具体的解密逻辑
     */
    public RequestDataDecryptApiFilter(ApiDataDecryptExecutor apiDataDecryptExecutor) {
        this.apiDataDecryptExecutor = apiDataDecryptExecutor;
    }

    /**
     * 执行请求数据解密逻辑：获取应用API上下文，根据加密配置解密请求参数，
     * 将解密后的数据规范化并存入交换上下文，然后继续执行后续过滤器。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数和前置过滤器存入的应用API数据
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} 解密处理完成后继续链路执行的结果
     */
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

    /**
     * 获取过滤器的执行顺序值。
     * <p>
     * 返回 {@link SortedApiEnum#REQUEST_DATA_DECRYPT_FILTER} 对应的顺序值，
     * 确保本过滤器在应用校验之后执行。
     *
     * @return 过滤器执行顺序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER.getOrder();
    }
}
