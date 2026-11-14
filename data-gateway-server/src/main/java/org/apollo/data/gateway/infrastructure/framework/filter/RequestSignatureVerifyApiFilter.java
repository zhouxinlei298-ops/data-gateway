package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.http.server.PathContainer;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * V3 请求签名校验过滤器。
 * <p>顺序固定在应用配置加载之后、请求解密之前；签名失败会中断后续业务链路。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class RequestSignatureVerifyApiFilter implements ApiFilter, Ordered {

    /**
     * V3 推送端点的路由路径。
     */
    private static final String V3_PUSH_DATA_PATH = "/openapi/V3/pushData";

    private final RequestSignatureVerifyExecutor requestSignatureVerifyExecutor;

    /**
     * 创建 V3 请求签名校验过滤器。
     *
     * @param requestSignatureVerifyExecutor 请求签名校验执行器
     */
    public RequestSignatureVerifyApiFilter(RequestSignatureVerifyExecutor requestSignatureVerifyExecutor) {
        this.requestSignatureVerifyExecutor = requestSignatureVerifyExecutor;
    }

    /**
     * 仅对 V3 推送接口执行签名校验，V1/V2 继续保持既有业务语义。
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        if (!isV3PushData(exchange.getRequest())) {
            return chain.filter(exchange);
        }
        return ApiFilterExecutionSupport.runBlocking(() -> {
            ApplicationAPIData applicationApiData =
                    exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
            ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
            requestSignatureVerifyExecutor.verify(exchange, applicationApiData);
        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 判断当前请求是否为 V3 数据推送端点。
     *
     * @param request 当前HTTP请求
     * @return 是否为 V3 数据推送请求
     */
    private boolean isV3PushData(ServerHttpRequest request) {
        return request != null
                && HttpMethod.POST == request.getMethod()
                && (V3_PUSH_DATA_PATH.equals(request.getURI().getRawPath())
                        || V3_PUSH_DATA_PATH.equals(routingPath(request)));
    }

    /**
     * 获取 MVC 路由匹配使用的路径，移除 matrix 参数并解码路径段。
     *
     * <p>raw path 与路由 path 任一命中 V3 时都必须验签，避免通过 path parameter 或编码路径绕过过滤器。</p>
     *
     * @param request 当前 HTTP 请求
     * @return 路由层匹配的路径
     */
    private String routingPath(ServerHttpRequest request) {
        StringBuilder routing = new StringBuilder();
        for (PathContainer.Element element : request.getPath().pathWithinApplication().elements()) {
            routing.append(element instanceof PathContainer.PathSegment
                    ? ((PathContainer.PathSegment) element).valueToMatch()
                    : element.value());
        }
        return routing.toString();
    }

    /**
     * 获取过滤器执行顺序。
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.REQUEST_SIGNATURE_VERIFY_FILTER.getOrder();
    }
}
