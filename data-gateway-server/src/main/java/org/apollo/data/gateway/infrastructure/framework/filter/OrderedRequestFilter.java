package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.springframework.core.Ordered;

/**
 * description: 排序请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:15:25
 */
public class OrderedRequestFilter implements RequestFilter, Ordered {

    private final RequestFilter delegate;

    private final int order;

    public OrderedRequestFilter(RequestFilter delegate, int order) {
        this.delegate = delegate;
        this.order = order;
    }

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        return this.delegate.filter(exchange, chain);
    }

    @Override
    public int getOrder() {
        return this.order;
    }
}
