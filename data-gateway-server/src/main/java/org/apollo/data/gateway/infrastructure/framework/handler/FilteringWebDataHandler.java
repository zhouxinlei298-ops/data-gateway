package org.apollo.data.gateway.infrastructure.framework.handler;

import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.chain.DefaultApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.context.RequestContextCleanupManager;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilterAdapter;
import org.apollo.data.gateway.infrastructure.framework.filter.OrderedApiFilter;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private RequestContextCleanupManager cleanupManager;
    private final List<ApiFilter> apiFilters;


    public FilteringWebDataHandler(List<ApiFilter> apiFilters) {
        this.apiFilters = loadFilters(apiFilters);
    }

    private static List<ApiFilter> loadFilters(List<ApiFilter> filters) {
        return filters.stream().map(filter -> {
            ApiFilterAdapter gatewayFilter = new ApiFilterAdapter(filter);
            if (filter instanceof Ordered) {
                int order = ((Ordered) filter).getOrder();
                return new OrderedApiFilter(gatewayFilter, order);
            }
            return gatewayFilter;
        }).collect(Collectors.toList());
    }

    @Override
    public Object handle(ServerApiDataExchange exchange) {
        List<ApiFilter> apiFilters = getApiFilters();
        AnnotationAwareOrderComparator.sort(apiFilters);
        Object filter;
        try {
            filter = new DefaultApiFilterChain(apiFilters).filter(exchange);
        } finally {
            exchange.getAttributes().clear();
            cleanupManager.cleanupAll();
        }
        return filter;
    }

}
