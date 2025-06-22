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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * description: API请求数据处理器
 * 负责管理和执行API过滤器链，确保请求在经过所有配置的过滤器后，上下文资源得到正确清理
 *
 * @author zhouxinlei
 * @since 2025-06-09 13:56:38
 */
@Getter
public class FilteringApiDataHandler implements ApiDataHandler {

    @Autowired
    private RequestContextCleanupManager cleanupManager;

    private final List<ApiFilter> sortedApiFilters;

    public FilteringApiDataHandler(List<ApiFilter> apiFilters) {
        this.sortedApiFilters = sortFilters(loadFilters(apiFilters));
    }

    /**
     * 加载并适配所有API过滤器
     */
    private static List<ApiFilter> loadFilters(List<ApiFilter> filters) {
        return filters.stream()
                .map(FilteringApiDataHandler::adaptFilter)
                .collect(Collectors.toList());
    }

    /**
     * 将过滤器适配为有序过滤器
     */
    private static ApiFilter adaptFilter(ApiFilter filter) {
        ApiFilterAdapter adaptedFilter = new ApiFilterAdapter(filter);
        if (filter instanceof Ordered) {
            int order = ((Ordered) filter).getOrder();
            return new OrderedApiFilter(adaptedFilter, order);
        }
        return adaptedFilter;
    }

    /**
     * 对过滤器进行排序（只在初始化时执行一次）
     *
     * @param filters API过滤器
     * @return List<ApiFilter>
     */
    private List<ApiFilter> sortFilters(List<ApiFilter> filters) {
        List<ApiFilter> sortedFilters = new ArrayList<>(filters);
        AnnotationAwareOrderComparator.sort(sortedFilters);
        return Collections.unmodifiableList(sortedFilters);
    }

    @Override
    public Object handle(ServerApiDataExchange exchange) {
        try {
            // 执行过滤器链
            return new DefaultApiFilterChain(sortedApiFilters).filter(exchange);
        } finally {
            // 确保资源清理
            cleanupResources(exchange);
        }
    }

    /**
     * 清理请求上下文资源
     */
    private void cleanupResources(ServerApiDataExchange exchange) {
        try {
            // 清除请求属性
            if (exchange != null) {
                exchange.getAttributes().clear();
            }

            // 执行所有注册的资源清理器
            cleanupManager.cleanupAll();
        } catch (Exception e) {
            // 记录清理过程中的异常（根据需要添加日志记录）
            System.err.println("请求资源清理过程中发生错误: " + e.getMessage());
        }
    }

}
