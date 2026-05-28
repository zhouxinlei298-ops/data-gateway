package org.apollo.data.gateway.infrastructure.framework.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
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

public class ServletServerHttpRequestAdapter implements ServerHttpRequest {

    private final HttpServletRequest request;
    private final HttpHeaders headers;
    private final URI uri;
    private final MultiValueMap<String, String> queryParams;
    private final MultiValueMap<String, HttpCookie> cookies;
    private final Map<String, Object> attributes;

    public ServletServerHttpRequestAdapter(HttpServletRequest request) {
        this.request = request;
        this.headers = initHeaders(request);
        this.uri = URI.create(request.getRequestURL().append(request.getQueryString() == null ? "" : "?" + request.getQueryString()).toString());
        this.queryParams = initQueryParams(request);
        this.cookies = initCookies(request);
        this.attributes = new HashMap<>();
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
}
