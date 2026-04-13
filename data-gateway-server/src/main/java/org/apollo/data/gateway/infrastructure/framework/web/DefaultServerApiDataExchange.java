package org.apollo.data.gateway.infrastructure.framework.web;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:44:42
 */
public class DefaultServerApiDataExchange implements ServerApiDataExchange {

    private RequestDataParam requestDataParam;

    private final HttpServletRequest request;

    private final HttpServletResponse response;

    private final Map<String, Object> attributes = new ConcurrentHashMap<>();

    public DefaultServerApiDataExchange(RequestDataParam requestDataParam,
                                        HttpServletRequest request,
                                        HttpServletResponse response) {
        this.requestDataParam = requestDataParam;
        this.request = request;
        this.response = response;
    }

    @Override
    public HttpServletRequest getRequest() {
        return this.request;
    }

    @Override
    public HttpServletResponse getResponse() {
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
