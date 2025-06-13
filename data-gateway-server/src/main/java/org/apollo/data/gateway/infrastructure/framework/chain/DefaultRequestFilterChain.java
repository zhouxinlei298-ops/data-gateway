package org.apollo.data.gateway.infrastructure.framework.chain;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.filter.RequestFilter;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;

import java.util.List;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:05:49
 */
public class DefaultRequestFilterChain implements RequestFilterChain {

    private final int index;

    @Getter
    private final List<RequestFilter> filters;

    public DefaultRequestFilterChain(List<RequestFilter> filters) {
        this.filters = filters;
        this.index = 0;
    }

    private DefaultRequestFilterChain(DefaultRequestFilterChain parent, int index) {
        this.filters = parent.getFilters();
        this.index = index;
    }

    @Override
    public Object filter(ServerWebDataExchange exchange) {
        if (this.index < filters.size()) {
            RequestFilter filter = filters.get(this.index);
            DefaultRequestFilterChain chain = new DefaultRequestFilterChain(this, this.index + 1);
            return filter.filter(exchange, chain);
        } else {
            return null;
        }
    }

}
