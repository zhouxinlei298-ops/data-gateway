package org.apollo.data.gateway.infrastructure.framework.datasource;

import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.net.url.UrlBuilder;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.support.DataGatewayResponseException;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.Map;

/**
 * description: HTTP请求执行器
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:07:24
 */
@Slf4j
@Component
public class HttpRpcExecutor implements RpcExecutor {

    private final WebClient webClient;

    public HttpRpcExecutor() {
        HttpClient httpClient = HttpClient
                .create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) Duration.ofMillis(500).toMillis())
                .doOnConnected(connection ->
                        connection
                                .addHandlerLast(new ReadTimeoutHandler((int) Duration.ofSeconds(15).getSeconds()))
                                .addHandlerLast(new WriteTimeoutHandler((int) Duration.ofSeconds(15).getSeconds()))
                );
        webClient = WebClient.builder()
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(configurer -> configurer
                                .defaultCodecs()
                                //最大 body 占用 16m 内存
                                .maxInMemorySize(16 * 1024 * 1024))
                        .build())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                //负载均衡器，改写url
                .build();
    }

    @Override
    public String exec(HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap) {
        HttpMethod method = getHttpMethod(httpStatement);
        String uri = buildRequestUri(httpStatement, method, paramMap);

        log.info("准备发送HTTP请求 - 方法: {}, URI: {}", method, uri);
        log.debug("请求头参数: {}", headerMap);
        log.debug("请求体参数: {}", paramMap);
        WebClient.RequestHeadersSpec<?> requestSpec = webClient.method(method)
                .uri(uri)
                .headers(headers -> setHeaders(headers, headerMap));

        if (requiresBody(method) && MapUtils.isNotEmpty(paramMap)) {
            requestSpec = ((WebClient.RequestBodySpec) requestSpec).body(BodyInserters.fromValue(paramMap));
        }

        return requestSpec.exchangeToMono(this::handleResponse)
                .block();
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

    private Mono<String> handleResponse(org.springframework.web.reactive.function.client.ClientResponse response) {
        HttpStatus status = response.statusCode();
        log.info("HTTP请求响应 - 状态码: {}", status);

        if (status.is2xxSuccessful()) {
            return response.bodyToMono(String.class)
                    .doOnNext(body -> log.debug("HTTP响应内容: {}", body));
        }

        return response.bodyToMono(String.class)
                .flatMap(body -> {
                    log.error("HTTP请求失败 - 状态码: {}, 响应内容: {}", status, body);
                    return Mono.error(new DataGatewayResponseException(
                            String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), body)));
                });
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
