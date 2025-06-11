package org.apollo.data.gateway.infrastructure.framework.config;

import org.apollo.data.gateway.infrastructure.framework.filter.RequestFilter;
import org.apollo.data.gateway.infrastructure.framework.handler.FilteringWebDataHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * description: 应用->启动配置
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:12:29
 */
@Configuration
public class StartConfig {

    @Bean
    public FilteringWebDataHandler filteringWebDataHandler(List<RequestFilter> requestFilters) {
        return new FilteringWebDataHandler(requestFilters);
    }
}
