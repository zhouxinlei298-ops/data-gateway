package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;

/**
 * description: Request Filter Adapter
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:54:54
 */
public class RequestFilterAdapter implements RequestFilter {

    private final RequestFilter delegate;

    public RequestFilterAdapter(RequestFilter delegate) {
        this.delegate = delegate;
    }

    @Override
    public void filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        this.delegate.filter(exchange, chain);
    }
}
