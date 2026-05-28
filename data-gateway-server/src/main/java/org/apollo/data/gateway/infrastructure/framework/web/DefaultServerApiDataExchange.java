package org.apollo.data.gateway.infrastructure.framework.web;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:44:42
 */
public class DefaultServerApiDataExchange implements ServerApiDataExchange {

    private RequestDataParam requestDataParam;

    private final ServerHttpRequest request;

    private final ServerHttpResponse response;

    private final Map<String, Object> attributes = new ConcurrentHashMap<>();

    public DefaultServerApiDataExchange(RequestDataParam requestDataParam,
                                        ServerHttpRequest request,
                                        ServerHttpResponse response) {
        this.requestDataParam = requestDataParam;
        this.request = request;
        this.response = response;
    }

    @Override
    public ServerHttpRequest getRequest() {
        return this.request;
    }

    @Override
    public ServerHttpResponse getResponse() {
        return this.response;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return this.attributes;
    }

    @Override
    public void setRequestDataParam(RequestDataParam requestDataParam) {
        this.requestDataParam = requestDataParam;
    }

    @Override
    public RequestDataParam getRequestDataParam() {
        return this.requestDataParam;
    }
}
