package org.apollo.data.gateway.infrastructure.framework.chain;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:05:49
 */
public class DefaultApiFilterChain implements ApiFilterChain {

    private final int index;

    @Getter
    private final List<ApiFilter> filters;

    public DefaultApiFilterChain(List<ApiFilter> filters) {
        this.filters = filters;
        this.index = 0;
    }

    private DefaultApiFilterChain(DefaultApiFilterChain parent, int index) {
        this.filters = parent.getFilters();
        this.index = index;
    }

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange) {
        return Mono.defer(() -> {
            if (this.index < filters.size()) {
                ApiFilter filter = filters.get(this.index);
                DefaultApiFilterChain chain = new DefaultApiFilterChain(this, this.index + 1);
                return filter.filter(exchange, chain);
            } else {
                return Mono.empty();
            }
        });
    }

}
