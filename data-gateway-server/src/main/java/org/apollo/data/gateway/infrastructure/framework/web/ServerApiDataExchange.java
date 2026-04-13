package org.apollo.data.gateway.infrastructure.framework.web;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.springframework.lang.Nullable;
import org.springframework.util.Assert;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;

/**
 * description: API请求-响应交互的契约。提供对API的访问 请求和响应，还公开了额外的服务器端处理 相关的属性和功能，如请求属性。
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:39:15
 */
public interface ServerApiDataExchange {

    /**
     * the current HTTP request.
     *
     * @return HttpServletRequest
     */
    HttpServletRequest getRequest();

    /**
     * the current HTTP response.
     *
     * @return HttpServletResponse
     */
    HttpServletResponse getResponse();

    /**
     * a mutable map of request attributes for the current exchange.
     *
     * @return Map<String, Object>
     */
    Map<String, Object> getAttributes();

    /**
     * 设置请求数据参数
     */
    void setRequestDataParam(RequestDataParam requestDataParam);

    /**
     * 请求数据参数
     *
     * @return RequestDataParam
     */
    RequestDataParam getRequestDataParam();

    /**
     * Return the request attribute value if present.
     *
     * @param name the attribute name
     * @param <T>  the attribute type
     * @return the attribute value
     */
    @SuppressWarnings("unchecked")
    @Nullable
    default <T> T getAttribute(String name) {
        return (T) getAttributes().get(name);
    }

    /**
     * Return the request attribute value or if not present raise an
     * {@link IllegalArgumentException}.
     *
     * @param name the attribute name
     * @param <T>  the attribute type
     * @return the attribute value
     */
    default <T> T getRequiredAttribute(String name) {
        T value = getAttribute(name);
        Assert.notNull(value, () -> "Required attribute '" + name + "' is missing");
        return value;
    }


    /**
     * Return the request attribute value, or a default, fallback value.
     *
     * @param name         the attribute name
     * @param defaultValue a default value to return instead
     * @param <T>          the attribute type
     * @return the attribute value
     */
    @SuppressWarnings("unchecked")
    default <T> T getAttributeOrDefault(String name, T defaultValue) {
        return (T) getAttributes().getOrDefault(name, defaultValue);
    }

}
