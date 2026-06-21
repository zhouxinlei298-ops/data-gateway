package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.core.Ordered;
import reactor.core.publisher.Mono;

/**
 * 排序API过滤器，将 {@link ApiFilter} 与 Spring {@link org.springframework.core.Ordered} 结合，
 * 为过滤器提供执行顺序控制能力。
 * <p>
 * 在过滤器链 {@link org.apollo.data.gateway.infrastructure.framework.chain.DefaultApiFilterChain} 初始化时，
 * 通过 {@link #getOrder()} 返回值确定过滤器的执行先后顺序，数值越小优先级越高。
 * 该类内部委托给实际的 {@code ApiFilter} 实现，自身仅负责排序逻辑。
 * <p>
 * 典型用法：将任意 {@code ApiFilter} 包装为 {@code OrderedApiFilter} 并指定排序值，
 * 然后注册到过滤器链中。
 *
 * @author zhouxinlei
 * @see ApiFilter
 * @see org.springframework.core.Ordered
 * @see org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum
 * @since 2025-06-09 14:15:25
 */
public class OrderedApiFilter implements ApiFilter, Ordered {

    private final ApiFilter delegate;

    private final int order;

    /**
     * 构造排序过滤器，包装指定的过滤器实例并设置执行顺序。
     *
     * @param delegate 被委托的API过滤器实例
     * @param order    执行顺序值，数值越小优先级越高
     */
    public OrderedApiFilter(ApiFilter delegate, int order) {
        this.delegate = delegate;
        this.order = order;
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

    /**
     * 获取过滤器的执行顺序值。
     *
     * @return 执行顺序值，数值越小优先级越高
     */
    @Override
    public int getOrder() {
        return this.order;
    }
}
