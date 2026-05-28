package org.apollo.data.gateway.infrastructure.framework.datasource;

import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.core.text.StrFormatter;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.framework.client.WebClientNamedContextFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.support.DataResponseException;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.function.Function;

/**
 * description: HTTP请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:07:24
 */
@Slf4j
@Component
public class HttpRpcExecutor implements RpcExecutor {

    private final WebClientNamedContextFactory webClientNamedContextFactory;
    private final ReactiveCircuitBreakerFactory reactiveCircuitBreakerFactory;

    public HttpRpcExecutor(WebClientNamedContextFactory webClientNamedContextFactory,
                           ReactiveCircuitBreakerFactory reactiveCircuitBreakerFactory) {
        this.webClientNamedContextFactory = webClientNamedContextFactory;
        this.reactiveCircuitBreakerFactory = reactiveCircuitBreakerFactory;
    }

    @Override
    public Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap) {
        String baseUri = httpStatement.getUri();
        String webClientName = resolveWebClientName(baseUri);
        WebClient webClient = webClientNamedContextFactory.getWebClient(webClientName);
        HttpMethod method = getHttpMethod(httpStatement);
        String uri = createRequestUri(httpStatement, method, paramMap);
        String circuitBreakerName = resolveCircuitBreakerName(appName, method, baseUri);

        log.info("准备发送HTTP请求 - 方法: {}, URI: {}", method, uri);
        log.debug("请求头参数: {}", headerMap);
        log.debug("请求体参数: {}", paramMap);

        ReactiveCircuitBreaker circuitBreaker = reactiveCircuitBreakerFactory.create(circuitBreakerName);

        WebClient.RequestHeadersSpec<?> requestSpec = webClient.method(method)
                .uri(uri)
                .headers(headers -> setHeaders(headers, headerMap));

        if (requiresBody(method) && MapUtils.isNotEmpty(paramMap)) {
            requestSpec = ((WebClient.RequestBodySpec) requestSpec).body(BodyInserters.fromValue(paramMap));
        }
        return circuitBreaker.run(requestSpec.exchangeToMono(this::handleResponse),
                handleFallback(appName));
    }

    private String resolveWebClientName(String baseUri) {
        if (StringUtils.isBlank(baseUri)) {
            return "default";
        }
        try {
            URI uri = new URI(baseUri);
            if (StringUtils.isNotBlank(uri.getScheme()) && StringUtils.isNotBlank(uri.getAuthority())) {
                return uri.getScheme() + "://" + uri.getAuthority();
            }
        } catch (URISyntaxException e) {
            log.debug("目标应用URI解析失败，使用原始URI作为WebClient名称: {}", baseUri, e);
        }
        int queryIndex = baseUri == null ? -1 : baseUri.indexOf('?');
        return queryIndex > -1 ? baseUri.substring(0, queryIndex) : baseUri;
    }

    private String resolveCircuitBreakerName(String appName, HttpMethod method, String baseUri) {
        String target = StringUtils.defaultIfBlank(appName, resolveWebClientName(baseUri));
        return target + ":" + method.name();
    }

    /**
     * 降级处理
     *
     * @param appName 应用名称
     * @return Function<Throwable, Mono<String>>
     */
    private static Function<Throwable, Mono<String>> handleFallback(String appName) {
        return throwable -> {
            // 熔断器的fallback逻辑，当请求失败或熔断时执行
            log.error("请求处理异常，触发熔断保护", throwable);
            // 根据实际需求返回默认响应或错误信息
            String errorMsg = StrFormatter.format("抱歉，{}接口调用失败，请稍后重试，感谢您的理解与耐心。", appName);
            return Mono.error(new DataResponseException(errorMsg));
        };
    }

    private HttpMethod getHttpMethod(HttpStatement httpStatement) {
        HttpCommandType commandType = httpStatement.getHttpCommandType();
        HttpMethod method = HttpMethod.valueOf(commandType.name());
        ArgumentAssert.notNull(method, "HTTP Method 不能为空");
        return method;
    }

    private String createRequestUri(HttpStatement httpStatement, HttpMethod method, Map<String, Object> paramMap) {
        String baseUri = httpStatement.getUri();
        if (!requiresBody(method) && MapUtils.isNotEmpty(paramMap)) {
            return appendQueryParams(baseUri, paramMap);
        }
        return baseUri;
    }

    private void setHeaders(HttpHeaders headers, Map<String, String> headerMap) {
        if (MapUtils.isNotEmpty(headerMap)) {
            headerMap.forEach(headers::add);
        }
    }

    private Mono<String> handleResponse(ClientResponse response) {
        HttpStatusCode status = response.statusCode();
        log.info("HTTP请求响应 - 状态码: {}", status);
        if (status.is2xxSuccessful()) {
            return response.bodyToMono(String.class);
        } else if (status == HttpStatus.FOUND) {
            // 处理302重定向
            String location = response.headers().header("Location").stream()
                    .findFirst()
                    .orElseThrow(() -> new DataResponseException("302重定向但缺少Location头"));

            String errorMessage = StrFormatter.format("检测到302重定向，新URL: {}", location);
            log.info(errorMessage);
            return Mono.error(new DataResponseException(String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), errorMessage)));
        } else {
            return response.bodyToMono(String.class).flatMap(body -> {
                String errorMsg = String.format("HTTP请求失败，状态码: %d",
                        response.statusCode().value());
                log.error(errorMsg);
                return Mono.error(new DataResponseException(String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), body)));
            });
        }
    }

    private String appendQueryParams(String baseUri, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return baseUri;
        }

        UrlBuilder urlBuilder = UrlBuilder.of(baseUri);
        params.forEach((key, value) -> urlBuilder.addQuery(key, URLEncodeUtil.encode(value.toString())));

        return urlBuilder.build();
    }

    private boolean requiresBody(HttpMethod method) {
        return method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.PATCH;
    }

    @Override
    public RpcTypeEnum getType() {
        return RpcTypeEnum.HTTP;
    }
}
