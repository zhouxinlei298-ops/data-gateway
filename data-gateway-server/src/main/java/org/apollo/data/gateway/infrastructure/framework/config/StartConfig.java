package org.apollo.data.gateway.infrastructure.framework.config;

import com.github.sparkzxl.log.event.HttpRequestLogListener;
import org.apollo.data.gateway.infrastructure.framework.filter.ApiFilter;
import org.apollo.data.gateway.infrastructure.framework.handler.FilteringApiDataHandler;
import org.apollo.data.gateway.infrastructure.framework.log.aop.ServerRequestLogAnnotationAdvisor;
import org.apollo.data.gateway.infrastructure.framework.log.aop.ServerRequestLogInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import java.util.List;

/**
 * description: 应用启动配置类，注册框架级别的核心 Bean
 * <p>
 * 集中管理 HTTP 请求日志处理、服务端请求日志拦截、
 * 以及 API 数据处理过滤器链等核心基础设施 Bean。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:12:29
 */
@Configuration
public class StartConfig {

    /**
     * HTTP 请求日志处理器，用于记录接口请求信息和耗时告警
     */
    @Autowired
    private HttpRequestLogHandler httpRequestLogHandler;

    /**
     * 注册 HTTP 请求日志监听器。
     * <p>
     * 将 {@link HttpRequestLogHandler} 中的消费者逻辑绑定到请求日志监听器，
     * 实现请求日志的异步处理和耗时告警。
     * </p>
     *
     * @return HTTP 请求日志监听器实例
     */
    @Bean
    public HttpRequestLogListener httpRequestLogListener() {
        return new HttpRequestLogListener(httpRequestLogHandler.getConsumer());
    }

    /**
     * 注册服务端请求日志拦截器。
     * <p>
     * 用于拦截带有 {@code @ServerRequestLog} 注解的 WebFlux/响应式接口，
     * 记录请求信息（适用于非 Servlet 环境的热点接口）。
     * </p>
     *
     * @return 服务端请求日志拦截器实例
     */
    @Bean
    public ServerRequestLogInterceptor serverRequestLogInterceptor() {
        return new ServerRequestLogInterceptor();
    }

    /**
     * 注册服务端请求日志注解切面顾问。
     * <p>
     * 将 {@link ServerRequestLogInterceptor} 绑定到切面，拦截所有带有
     * {@code @ServerRequestLog} 注解的方法，优先级设为最高。
     * </p>
     *
     * @param serverRequestLogInterceptor 服务端请求日志拦截器
     * @return 注解切面顾问实例
     */
    @Bean
    public ServerRequestLogAnnotationAdvisor serverRequestLogAnnotationAdvisor(ServerRequestLogInterceptor serverRequestLogInterceptor) {
        return new ServerRequestLogAnnotationAdvisor(serverRequestLogInterceptor, Ordered.HIGHEST_PRECEDENCE);
    }

    /**
     * 注册 API 数据过滤处理器。
     * <p>
     * 收集所有实现了 {@link ApiFilter} 接口的过滤器 Bean，
     * 构建完整的 API 数据处理过滤器链。
     * </p>
     *
     * @param apiFilters Spring 容器中所有 ApiFilter 实现类的列表
     * @return API 数据过滤处理器实例
     */
    @Bean
    public FilteringApiDataHandler filteringApiDataHandler(List<ApiFilter> apiFilters) {
        return new FilteringApiDataHandler(apiFilters);
    }
}
