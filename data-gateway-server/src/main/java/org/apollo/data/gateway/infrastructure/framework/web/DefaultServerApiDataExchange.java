package org.apollo.data.gateway.infrastructure.framework.web;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ServerApiDataExchange的默认实现。
 * <p>
 * 封装了单次API请求处理过程中的核心上下文数据，包括请求数据参数、
 * ServerHttpRequest/ServerHttpResponse以及请求级别的属性缓存Map。
 * 在ApiFilter链路中通过该对象在Filter之间传递共享状态。
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:44:42
 */
public class DefaultServerApiDataExchange implements ServerApiDataExchange {

    /**
     * 请求数据参数实体，包含原始请求参数和映射后的数据
     */
    private final RequestDataParam requestDataParam;

    /**
     * 响应式ServerHttpRequest，提供请求头、查询参数、Cookie等信息
     */
    private final ServerHttpRequest request;

    /**
     * 响应式ServerHttpResponse，提供响应写入能力
     */
    private final ServerHttpResponse response;

    /**
     * 请求级别的属性缓存，用于在Filter链路中传递共享数据（如环境变量缓存）
     */
    private final Map<String, Object> attributes = new ConcurrentHashMap<>();

    /**
     * 构造DefaultServerApiDataExchange实例
     *
     * @param requestDataParam 请求数据参数实体
     * @param request          响应式HTTP请求对象
     * @param response         响应式HTTP响应对象
     */
    public DefaultServerApiDataExchange(RequestDataParam requestDataParam,
                                        ServerHttpRequest request,
                                        ServerHttpResponse response) {
        this.requestDataParam = requestDataParam;
        this.request = request;
        this.response = response;
    }

    /**
     * 获取响应式HTTP请求对象
     *
     * @return ServerHttpRequest实例
     */
    @Override
    public ServerHttpRequest getRequest() {
        return this.request;
    }

    /**
     * 获取响应式HTTP响应对象
     *
     * @return ServerHttpResponse实例
     */
    @Override
    public ServerHttpResponse getResponse() {
        return this.response;
    }

    /**
     * 获取请求级别的属性缓存Map
     *
     * @return 属性Map，线程安全（ConcurrentHashMap）
     */
    @Override
    public Map<String, Object> getAttributes() {
        return this.attributes;
    }

    /**
     * 获取请求数据参数实体
     *
     * @return RequestDataParam实例
     */
    @Override
    public RequestDataParam getRequestDataParam() {
        return this.requestDataParam;
    }
}
