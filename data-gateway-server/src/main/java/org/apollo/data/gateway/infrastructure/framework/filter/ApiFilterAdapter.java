package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * API过滤器适配器，提供对 {@link ApiFilter} 的委托包装能力。
 * <p>
 * 该类实现了 {@link ApiFilter} 接口，内部持有一个被委托的 {@code ApiFilter} 实例，
 * 所有 {@link #filter} 调用均转发给委托对象。此设计模式便于在运行时动态组合过滤器，
 * 或在不修改原始过滤器实现的前提下增加额外行为（如日志、监控、排序等）。
 * <p>
 * 配合 {@link OrderedApiFilter} 使用时，可为不具备排序能力的过滤器添加执行顺序控制。
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:54:54
 * @see ApiFilter
 * @see OrderedApiFilter
 */
public class ApiFilterAdapter implements ApiFilter {

    private final ApiFilter delegate;

    /**
     * 构造适配器，包装指定的过滤器实例。
     *
     * @param delegate 被委托的API过滤器实例，所有 filter 调用将转发给此对象
     */
    public ApiFilterAdapter(ApiFilter delegate) {
        this.delegate = delegate;
    }

    /**
     * 执行过滤器逻辑，将请求委托给内部持有的过滤器实例处理。
     *
     * @param exchange 服务端API数据交换对象，包含请求参数、响应体和属性上下文
     * @param chain    过滤器链，用于将请求传递给下一个过滤器
     * @return {@code Mono<Object>} 委托过滤器的处理结果
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return this.delegate.filter(exchange, chain);
    }
}
