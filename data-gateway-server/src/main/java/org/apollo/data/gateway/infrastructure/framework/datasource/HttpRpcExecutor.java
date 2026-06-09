package org.apollo.data.gateway.infrastructure.framework.datasource;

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
import org.apollo.data.gateway.infrastructure.support.RpcResponseException;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * description: 基于WebClient的HTTP RPC请求执行器，负责向目标应用发起HTTP请求并处理响应。
 * <p>
 * 支持GET/POST/PUT/PATCH/DELETE等HTTP方法，集成熔断器保护，自动处理查询参数拼接、
 * 请求头设置、302重定向处理及错误响应解析。通过 {@link WebClientNamedContextFactory} 管理
 * 不同目标地址的WebClient实例，实现连接池隔离。
 *
 * @author zhouxinlei
 * @since 2025-06-16 15:07:24
 */
@Slf4j
@Component
public class HttpRpcExecutor implements RpcExecutor {

    private static final Pattern ENCODED_PERCENT_PATTERN = Pattern.compile("%25([0-9a-fA-F]{2})");

    private final WebClientNamedContextFactory webClientNamedContextFactory;
    private final ReactiveCircuitBreakerFactory reactiveCircuitBreakerFactory;

    /**
     * 构造函数，注入WebClient工厂和熔断器工厂。
     *
     * @param webClientNamedContextFactory   按目标地址管理WebClient实例的工厂
     * @param reactiveCircuitBreakerFactory  响应式熔断器工厂，用于为每个请求创建熔断器
     */
    public HttpRpcExecutor(WebClientNamedContextFactory webClientNamedContextFactory,
                           ReactiveCircuitBreakerFactory reactiveCircuitBreakerFactory) {
        this.webClientNamedContextFactory = webClientNamedContextFactory;
        this.reactiveCircuitBreakerFactory = reactiveCircuitBreakerFactory;
    }

    /**
     * 执行HTTP RPC请求（Map参数版本），将参数Map委托给通用执行方法。
     *
     * @param appName       目标应用名称，用于熔断器命名和日志标识
     * @param httpStatement HTTP请求映射信息，包含URI、请求方法等
     * @param headerMap     自定义请求头键值对
     * @param paramMap      请求参数键值对，GET请求将拼接为查询参数，POST等请求将作为请求体
     * @return 响应体字符串的Mono
     */
    @Override
    public Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Map<String, Object> paramMap) {
        return exec(appName, httpStatement, headerMap, (Object) paramMap);
    }

    /**
     * 执行HTTP RPC请求（通用Object请求体版本），核心执行逻辑。
     * <p>
     * 根据请求方法自动决定参数传递方式：GET/DELETE拼接查询参数，POST/PUT/PATCH使用请求体。
     * 请求经过熔断器保护，失败时触发降级处理。
     *
     * @param appName       目标应用名称，用于熔断器命名和日志标识
     * @param httpStatement HTTP请求映射信息，包含URI、请求方法等
     * @param headerMap     自定义请求头键值对
     * @param payload       请求体对象，可以是Map或任意POJO
     * @return 响应体字符串的Mono
     */
    @Override
    public Mono<String> exec(String appName, HttpStatement httpStatement, Map<String, String> headerMap, Object payload) {
        String baseUri = httpStatement.uri();
        String webClientName = resolveWebClientName(baseUri);
        WebClient webClient = webClientNamedContextFactory.getWebClient(webClientName);
        HttpMethod method = getHttpMethod(httpStatement);
        String uri = createRequestUri(httpStatement, method, payload);
        String circuitBreakerName = resolveCircuitBreakerName(appName, method, baseUri);

        log.info("准备发送HTTP请求 - 方法: {}, URI: {}", method, uri);
        log.debug("请求头参数: {}", headerMap);
        log.debug("请求体参数: {}", payload);

        ReactiveCircuitBreaker circuitBreaker = reactiveCircuitBreakerFactory.create(circuitBreakerName);

        WebClient.RequestHeadersSpec<?> requestSpec = webClient.method(method)
                .uri(uri)
                .headers(headers -> setHeaders(headers, headerMap));

        if (requiresBody(method) && hasBody(payload)) {
            requestSpec = ((WebClient.RequestBodySpec) requestSpec).body(BodyInserters.fromValue(payload));
        }
        return circuitBreaker.run(requestSpec.exchangeToMono(this::handleResponse),
                handleFallback(appName, method, uri, circuitBreakerName));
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
     * @param appName            应用名称
     * @param method             HTTP 方法
     * @param uri                请求 URI
     * @param circuitBreakerName 熔断器名称
     * @return Function<Throwable, Mono<String>>
     */
    private static Function<Throwable, Mono<String>> handleFallback(String appName,
                                                                    HttpMethod method,
                                                                    String uri,
                                                                    String circuitBreakerName) {
        return throwable -> {
            // 熔断器的fallback逻辑，当请求失败或熔断时执行
            log.error(buildFallbackLogMessage(appName, method, uri, circuitBreakerName, throwable));
            log.debug("HTTP RPC熔断异常堆栈: appName={}, method={}, uri={}, circuitBreaker={}",
                    appName, method, uri, circuitBreakerName, throwable);
            // 根据实际需求返回默认响应或错误信息
            String errorMsg = StrFormatter.format("抱歉，{}接口调用失败，请稍后重试，感谢您的理解与耐心。", appName);
            return Mono.error(new RpcResponseException(errorMsg));
        };
    }

    static String buildFallbackLogMessage(String appName,
                                          HttpMethod method,
                                          String uri,
                                          String circuitBreakerName,
                                          Throwable throwable) {
        String exceptionName = throwable == null ? "unknown" : throwable.getClass().getSimpleName();
        String exceptionMessage = throwable == null ? "" : StringUtils.defaultString(throwable.getMessage());
        return StrFormatter.format(
                "HTTP RPC调用异常，触发熔断保护: appName={}, method={}, uri={}, circuitBreaker={}, exception={}, message={}",
                appName, method, uri, circuitBreakerName, exceptionName, exceptionMessage);
    }

    private HttpMethod getHttpMethod(HttpStatement httpStatement) {
        HttpCommandType commandType = httpStatement.httpCommandType();
        HttpMethod method = HttpMethod.valueOf(commandType.name());
        ArgumentAssert.notNull(method, "HTTP Method 不能为空");
        return method;
    }

    private String createRequestUri(HttpStatement httpStatement, HttpMethod method, Object payload) {
        String baseUri = httpStatement.uri();
        if (!requiresBody(method) && payload instanceof Map<?, ?> paramMap && MapUtils.isNotEmpty(paramMap)) {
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
                    .orElseThrow(() -> new RpcResponseException("302重定向但缺少Location头"));

            String errorMessage = StrFormatter.format("检测到302重定向，新URL: {}", location);
            log.info(errorMessage);
            return Mono.error(new RpcResponseException(String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), errorMessage)));
        } else {
            return response.bodyToMono(String.class).flatMap(body -> {
                String errorMsg = String.format("HTTP请求失败，状态码: %d",
                        response.statusCode().value());
                log.error(errorMsg);
                return Mono.error(new RpcResponseException(String.format("HTTP请求失败，状态码: %d，详情: %s", status.value(), body)));
            });
        }
    }

    private String appendQueryParams(String baseUri, Map<?, ?> params) {
        if (params == null || params.isEmpty()) {
            return baseUri;
        }

        StringBuilder uriBuilder = new StringBuilder(UrlBuilder.of(baseUri).build());
        uriBuilder.append(baseUri.contains("?") ? "&" : "?");
        params.forEach((key, value) -> {
            if (uriBuilder.charAt(uriBuilder.length() - 1) != '?' && uriBuilder.charAt(uriBuilder.length() - 1) != '&') {
                uriBuilder.append('&');
            }
            uriBuilder.append(encodeQueryPart(String.valueOf(key)))
                    .append('=')
                    .append(encodeQueryPart(String.valueOf(value)));
        });
        return uriBuilder.toString();
    }

    private boolean requiresBody(HttpMethod method) {
        return method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.PATCH;
    }

    private boolean hasBody(Object payload) {
        if (payload == null) {
            return false;
        }
        if (payload instanceof Map<?, ?> map) {
            return !map.isEmpty();
        }
        return true;
    }

    private String encodeQueryPart(String value) {
        String encoded = URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
        return ENCODED_PERCENT_PATTERN.matcher(encoded).replaceAll("%$1");
    }

    /**
     * 获取当前执行器支持的RPC类型。
     *
     * @return 固定返回 {@link RpcTypeEnum#HTTP}
     */
    @Override
    public RpcTypeEnum getType() {
        return RpcTypeEnum.HTTP;
    }
}
