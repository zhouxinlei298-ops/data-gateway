package org.apollo.data.gateway.infrastructure.framework.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Flux;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * Servlet环境下的ServerHttpRequest适配器。
 * <p>
 * 将Jakarta Servlet的HttpServletRequest适配为Spring WebFlux的ServerHttpRequest接口，
 * 使得基于ServerHttpRequest抽象的组件（如ServerRequestUtils、ApiFilter链路）可以
 * 在MVC/Servlet环境下正常工作，而无需依赖完整的WebFlux运行时。
 * <p>
 * 注意：getBody()返回空Flux，因为请求体读取由Servlet容器管理。
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public class ServletServerHttpRequestAdapter implements ServerHttpRequest {

    /**
     * 被适配的Servlet原始请求
     */
    private final HttpServletRequest request;
    /**
     * 从Servlet请求中提取的HTTP头
     */
    private final HttpHeaders headers;
    /**
     * 从Servlet请求中构建的URI
     */
    private final URI uri;
    /**
     * 从Servlet请求中解析的查询参数
     */
    private final MultiValueMap<String, String> queryParams;
    /**
     * 从Servlet请求中解析的Cookie
     */
    private final MultiValueMap<String, HttpCookie> cookies;
    /**
     * 请求属性Map，用于存储附加数据
     */
    private final Map<String, Object> attributes;

    /**
     * 构造ServletServerHttpRequestAdapter实例
     * <p>
     * 从HttpServletRequest中提取并缓存headers、URI、queryParams和cookies
     *
     * @param request Jakarta Servlet原始请求对象
     */
    public ServletServerHttpRequestAdapter(HttpServletRequest request) {
        this.request = request;
        this.headers = initHeaders(request);
        this.uri = URI.create(request.getRequestURL().append(request.getQueryString() == null ? "" : "?" + request.getQueryString()).toString());
        this.queryParams = initQueryParams(request);
        this.cookies = initCookies(request);
        this.attributes = initAttributes(request);
    }

    private static HttpHeaders initHeaders(HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        Enumeration<String> headerNames = request.getHeaderNames();
        if (headerNames == null) {
            return headers;
        }
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            headers.put(name, Collections.list(request.getHeaders(name)));
        }
        return headers;
    }

    /**
     * 仅桥接 V3 原始 body bytes，避免把 Servlet 容器内部属性暴露到 ApiFilter 链路。
     */
    private static Map<String, Object> initAttributes(HttpServletRequest request) {
        Map<String, Object> attributes = new HashMap<>();
        Object rawRequestBody = request.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        if (rawRequestBody instanceof byte[] bodyBytes) {
            attributes.put(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, bodyBytes);
        }
        return attributes;
    }

    private static MultiValueMap<String, String> initQueryParams(HttpServletRequest request) {
        MultiValueMap<String, String> queryParams = UriComponentsBuilder.fromUriString(request.getRequestURI())
                .query(request.getQueryString())
                .build()
                .getQueryParams();
        if (!queryParams.isEmpty()) {
            return queryParams;
        }
        LinkedMultiValueMap<String, String> fallback = new LinkedMultiValueMap<>();
        request.getParameterMap().forEach((name, values) -> {
            for (String value : values) {
                fallback.add(name, value);
            }
        });
        return fallback;
    }

    private static MultiValueMap<String, HttpCookie> initCookies(HttpServletRequest request) {
        LinkedMultiValueMap<String, HttpCookie> cookies = new LinkedMultiValueMap<>();
        Cookie[] servletCookies = request.getCookies();
        if (servletCookies == null) {
            return cookies;
        }
        for (Cookie cookie : servletCookies) {
            cookies.add(cookie.getName(), new HttpCookie(cookie.getName(), cookie.getValue()));
        }
        return cookies;
    }

    @Override
    public String getId() {
        return request.getRequestId();
    }

    @Override
    public RequestPath getPath() {
        return RequestPath.parse(uri, request.getContextPath());
    }

    @Override
    public MultiValueMap<String, String> getQueryParams() {
        return queryParams;
    }

    @Override
    public MultiValueMap<String, HttpCookie> getCookies() {
        return cookies;
    }

    @Override
    public InetSocketAddress getLocalAddress() {
        return new InetSocketAddress(request.getLocalAddr(), request.getLocalPort());
    }

    @Override
    public InetSocketAddress getRemoteAddress() {
        return new InetSocketAddress(request.getRemoteAddr(), request.getRemotePort());
    }

    @Override
    public Flux<DataBuffer> getBody() {
        return Flux.empty();
    }

    @Override
    public HttpMethod getMethod() {
        return HttpMethod.valueOf(request.getMethod());
    }

    @Override
    public URI getURI() {
        return uri;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    @Override
    public HttpHeaders getHeaders() {
        return headers;
    }
}
