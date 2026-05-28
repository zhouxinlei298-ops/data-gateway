package org.apollo.data.gateway.infrastructure.framework.config;

import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.handler.FilteringApiDataHandler;
import org.apollo.data.gateway.infrastructure.framework.log.aop.ServerRequestLogAnnotationAdvisor;
import org.apollo.data.gateway.infrastructure.framework.log.aop.ServerRequestLogInterceptor;
import com.github.sparkzxl.log.event.HttpRequestLogListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import java.util.List;

/**
 * description: 应用->启动配置
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:12:29
 */
@Configuration
public class StartConfig {

    @Autowired
    private HttpRequestLogHandler httpRequestLogHandler;

    @Bean
    public HttpRequestLogListener httpRequestLogListener() {
        return new HttpRequestLogListener(httpRequestLogHandler.getConsumer());
    }

    @Bean
    public ServerRequestLogInterceptor serverRequestLogInterceptor() {
        return new ServerRequestLogInterceptor();
    }

    @Bean
    public ServerRequestLogAnnotationAdvisor serverRequestLogAnnotationAdvisor(ServerRequestLogInterceptor serverRequestLogInterceptor) {
        return new ServerRequestLogAnnotationAdvisor(serverRequestLogInterceptor, Ordered.HIGHEST_PRECEDENCE);
    }

    @Bean
    public FilteringApiDataHandler filteringApiDataHandler(List<ApiFilter> apiFilters) {
        return new FilteringApiDataHandler(apiFilters);
    }
}
