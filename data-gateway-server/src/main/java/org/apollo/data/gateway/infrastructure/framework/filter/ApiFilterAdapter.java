package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

/**
 * description: Request Filter Adapter
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:54:54
 */
public class ApiFilterAdapter implements ApiFilter {

    private final ApiFilter delegate;

    public ApiFilterAdapter(ApiFilter delegate) {
        this.delegate = delegate;
    }

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return this.delegate.filter(exchange, chain);
    }
}
