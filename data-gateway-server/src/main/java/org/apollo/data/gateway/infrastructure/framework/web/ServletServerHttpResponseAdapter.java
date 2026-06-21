package org.apollo.data.gateway.infrastructure.framework.web;

import jakarta.servlet.http.HttpServletResponse;
import org.reactivestreams.Publisher;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseCookie;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Mono;

import java.util.function.Supplier;

/**
 * Servlet环境下的ServerHttpResponse适配器。
 * <p>
 * 将Jakarta Servlet的HttpServletResponse适配为Spring WebFlux的ServerHttpResponse接口，
 * 使得基于ServerHttpResponse抽象的组件可以在MVC/Servlet环境下正常工作。
 * <p>
 * 注意：writeWith/writeAndFlushWith/setComplete均返回Mono.empty()，
 * 实际的响应写出由Spring MVC/Servlet容器管理。
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public class ServletServerHttpResponseAdapter implements ServerHttpResponse {

    /**
     * 被适配的Servlet原始响应
     */
    private final HttpServletResponse response;
    /**
     * 响应头
     */
    private final HttpHeaders headers = new HttpHeaders();
    /**
     * 响应Cookie
     */
    private final MultiValueMap<String, ResponseCookie> cookies = new LinkedMultiValueMap<>();
    /**
     * 数据缓冲区工厂
     */
    private final DataBufferFactory bufferFactory = new DefaultDataBufferFactory();
    /**
     * HTTP状态码
     */
    private HttpStatusCode statusCode;

    /**
     * 构造ServletServerHttpResponseAdapter实例
     *
     * @param response Jakarta Servlet原始响应对象
     */
    public ServletServerHttpResponseAdapter(HttpServletResponse response) {
        this.response = response;
    }

    /**
     * 设置HTTP响应状态码
     * <p>
     * 同时设置Servlet原始响应的状态码。如果响应已提交则不执行设置
     *
     * @param status HTTP状态码
     * @return 设置成功返回true，响应已提交时返回false
     */
    @Override
    public boolean setStatusCode(HttpStatusCode status) {
        if (isCommitted()) {
            return false;
        }
        this.statusCode = status;
        response.setStatus(status.value());
        return true;
    }

    /**
     * 获取当前HTTP响应状态码
     *
     * @return HTTP状态码
     */
    @Override
    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    /**
     * 获取响应Cookie集合
     *
     * @return Cookie的MultiValueMap
     */
    @Override
    public MultiValueMap<String, ResponseCookie> getCookies() {
        return cookies;
    }

    /**
     * 添加响应Cookie
     *
     * @param cookie 要添加的ResponseCookie
     */
    @Override
    public void addCookie(ResponseCookie cookie) {
        cookies.add(cookie.getName(), cookie);
    }

    /**
     * 获取数据缓冲区工厂
     *
     * @return DataBufferFactory实例
     */
    @Override
    public DataBufferFactory bufferFactory() {
        return bufferFactory;
    }

    /**
     * 注册响应提交前的回调动作（当前为空实现，响应写出由Spring MVC管理）
     *
     * @param action 提交前执行的Mono动作
     */
    @Override
    public void beforeCommit(Supplier<? extends Mono<Void>> action) {
        // Response writing remains owned by Spring MVC for this endpoint.
    }

    /**
     * 检查响应是否已提交
     *
     * @return 已提交返回true，否则返回false
     */
    @Override
    public boolean isCommitted() {
        return response.isCommitted();
    }

    /**
     * 写入响应体（当前返回Mono.empty()，实际写出由Spring MVC管理）
     *
     * @param body 响应体数据流
     * @return Mono<Void>
     */
    @Override
    public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
        return Mono.empty();
    }

    /**
     * 写入并刷新响应体（当前返回Mono.empty()，实际写出由Spring MVC管理）
     *
     * @param body 响应体数据流的流
     * @return Mono<Void>
     */
    @Override
    public Mono<Void> writeAndFlushWith(Publisher<? extends Publisher<? extends DataBuffer>> body) {
        return Mono.empty();
    }

    /**
     * 标记响应完成（当前返回Mono.empty()，实际由Spring MVC管理）
     *
     * @return Mono<Void>
     */
    @Override
    public Mono<Void> setComplete() {
        return Mono.empty();
    }

    /**
     * 获取响应头
     *
     * @return HttpHeaders实例
     */
    @Override
    public HttpHeaders getHeaders() {
        return headers;
    }
}
