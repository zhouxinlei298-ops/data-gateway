package org.apollo.data.gateway.infrastructure.framework.datasource;

import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.net.url.UrlBuilder;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.infrastructure.framework.client.WebClientNamedContextFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.support.DataGatewayResponseException;
import org.apollo.data.gateway.infrastructure.support.RetryableWebClientException;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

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
    private final RetryRegistry retryRegistry;

    public HttpRpcExecutor(WebClientNamedContextFactory webClientNamedContextFactory, RetryRegistry retryRegistry) {
        this.webClientNamedContextFactory = webClientNamedContextFactory;
        this.retryRegistry = retryRegistry;
    }

    @Override
    public String exec(Integer maxRetries, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap) {
        String baseUri = httpStatement.getUri();
        WebClient webClient = webClientNamedContextFactory.getWebClient(baseUri);
        HttpMethod method = getHttpMethod(httpStatement);
        String uri = buildRequestUri(httpStatement, method, paramMap);

        // 创建重试配置
        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(maxRetries)
                .waitDuration(Duration.ofMillis(500))
                .retryOnException(e -> {
                    // 只对特定异常进行重试
                    return e instanceof RetryableWebClientException
                            || e instanceof WebClientRequestException
                            || e instanceof WebClientResponseException;
                })
                .build();

        // 创建重试器
        Retry retry = retryRegistry.retry("http-rpc-" + method + "-" + baseUri, retryConfig);
        log.info("准备发送HTTP请求 - 方法: {}, URI: {}", method, uri);
        log.debug("请求头参数: {}", headerMap);
        log.debug("请求体参数: {}", paramMap);

        // 用于记录重试次数
        AtomicInteger retryCount = new AtomicInteger(0);
        // 使用重试装饰请求执行
        return Retry.decorateSupplier(retry, () -> {
            WebClient.RequestHeadersSpec<?> requestSpec = webClient.method(method)
                    .uri(uri)
                    .headers(headers -> setHeaders(headers, headerMap));

            if (requiresBody(method) && MapUtils.isNotEmpty(paramMap)) {
                requestSpec = ((WebClient.RequestBodySpec) requestSpec).body(BodyInserters.fromValue(paramMap));
            }

            return requestSpec.exchangeToMono(clientResponse -> handleResponse(clientResponse, retryCount)).block();
        }).get();
    }

    private HttpMethod getHttpMethod(HttpStatement httpStatement) {
        HttpCommandType commandType = httpStatement.getHttpCommandType();
        HttpMethod method = HttpMethod.resolve(commandType.name());
        ArgumentAssert.notNull(method, "HTTP Method 不能为空");
        return method;
    }

    private String buildRequestUri(HttpStatement httpStatement, HttpMethod method, Map<String, Object> paramMap) {
        String baseUri = httpStatement.getUri();
        if (!requiresBody(method) && MapUtils.isNotEmpty(paramMap)) {
            return appendQueryParams(baseUri, paramMap);
        }
        return baseUri;
    }

    private void setHeaders(org.springframework.http.HttpHeaders headers, Map<String, String> headerMap) {
        if (MapUtils.isNotEmpty(headerMap)) {
            headerMap.forEach(headers::add);
        }
    }

    private Mono<String> handleResponse(ClientResponse response, AtomicInteger retryCount) {
        HttpStatus status = response.statusCode();
        log.info("HTTP请求响应 - 状态码: {}", status);
        if (status.is2xxSuccessful()) {
            return response.bodyToMono(String.class);
        } else {
            return response.bodyToMono(String.class).flatMap(body -> {
                String errorMsg = String.format("HTTP请求失败，状态码: %d，详情: %s",
                        response.statusCode().value(), body);
                log.error(errorMsg);
                // 根据状态码决定是否重试
                if (shouldRetryOnStatus(response.statusCode())) {
                    int attempt = retryCount.incrementAndGet();
                    log.warn("HTTP请求失败但可重试 - 状态码: {},第 {} 次尝试", status, attempt);
                    return Mono.error(new RetryableWebClientException(errorMsg));
                } else {
                    return Mono.error(new DataGatewayResponseException(
                            String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), body)));
                }

            });
        }
    }

    // 判断是否应该根据状态码重试
    private boolean shouldRetryOnStatus(HttpStatus status) {
        // 可配置的重试状态码列表
        return status != HttpStatus.OK;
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
