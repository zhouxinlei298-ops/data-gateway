package org.apollo.data.gateway.infrastructure.framework.handler;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.chain.DefaultRequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.filter.OrderedRequestFilter;
import org.apollo.data.gateway.infrastructure.framework.filter.RequestFilter;
import org.apollo.data.gateway.infrastructure.framework.filter.RequestFilterAdapter;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;

import java.util.List;
import java.util.stream.Collectors;

/**
 * description: Filtering Web Data Handler
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:56:38
 */
@Getter
public class FilteringWebDataHandler implements WebDataHandler {

    private final List<RequestFilter> requestFilters;

    public FilteringWebDataHandler(List<RequestFilter> requestFilters) {
        this.requestFilters = loadFilters(requestFilters);
    }

    private static List<RequestFilter> loadFilters(List<RequestFilter> filters) {
        return filters.stream().map(filter -> {
            RequestFilterAdapter gatewayFilter = new RequestFilterAdapter(filter);
            if (filter instanceof Ordered) {
                int order = ((Ordered) filter).getOrder();
                return new OrderedRequestFilter(gatewayFilter, order);
            }
            return gatewayFilter;
        }).collect(Collectors.toList());
    }

    @Override
    public Object handle(ServerWebDataExchange exchange) {
        List<RequestFilter> requestFilters = getRequestFilters();
        AnnotationAwareOrderComparator.sort(requestFilters);
        return new DefaultRequestFilterChain(requestFilters).filter(exchange);
    }

}
