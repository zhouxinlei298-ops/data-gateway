package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.core.Ordered;

/**
 * description: 排序请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:15:25
 */
public class OrderedApiFilter implements ApiFilter, Ordered {

    private final ApiFilter delegate;

    private final int order;

    public OrderedApiFilter(ApiFilter delegate, int order) {
        this.delegate = delegate;
        this.order = order;
    }

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return this.delegate.filter(exchange, chain);
    }

    @Override
    public int getOrder() {
        return this.order;
    }
}
