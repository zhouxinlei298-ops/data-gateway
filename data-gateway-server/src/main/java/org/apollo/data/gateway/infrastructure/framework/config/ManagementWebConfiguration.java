package org.apollo.data.gateway.infrastructure.framework.config;

import java.io.IOException;
import java.util.List;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.infrastructure.framework.interceptor.PreAuthInterceptor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 为管理面入口固定注册登录保护和请求上下文清理。
 *
 * <p>
 * 覆盖后台管理资源与租户上下文接口，不更改数据面及公开登录入口。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see PreAuthInterceptor
 */
@Configuration(proxyBeanMethods = false)
public class ManagementWebConfiguration implements WebMvcConfigurer {

    /**
     * 在框架请求头上下文处理之后校验登录，确保审计身份取自可信登录记录。
     *
     * @param registry MVC 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        PreAuthInterceptor preAuth = new PreAuthInterceptor();
        registry.addInterceptor(new HandlerInterceptor() {
            /** {@inheritDoc} */
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                // 直接调用认证入口，避免动态 SPI 的 include/exclude 配置取消管理面固定保护。
                preAuth.doPreHandle(request, response, handler);
                return true;
            }
        })
            .addPathPatterns("/admin/**", "/oauth/change-tenant", "/oauth/context-tenant")
            .order(Ordered.LOWEST_PRECEDENCE);
    }

    /**
     * 注册独立的上下文清理过滤器，覆盖登录失败和控制器异常等提前结束的请求。
     *
     * @return 仅匹配管理面资源的过滤器注册配置
     */
    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> managementContextFilter() {
        FilterRegistrationBean<OncePerRequestFilter> registration = new FilterRegistrationBean<>();
        registration.setName("managementContextFilter");
        registration.setFilter(new ManagementContextFilter());
        registration.setUrlPatterns(List.of("/admin/*", "/oauth/change-tenant", "/oauth/context-tenant"));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * 包围整个 MVC 链清理线程上下文，即使可配置拦截器先于固定登录校验失败也不残留身份。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     * @see RequestLocalContextHolder
     */
    private static final class ManagementContextFilter extends OncePerRequestFilter {

        /**
         * 清除旧上下文后执行请求，并在所有同步退出路径中清理当前线程。
         *
         * @param request 当前请求
         * @param response 当前响应
         * @param filterChain 下游 Servlet 过滤器链
         * @throws ServletException 下游 Servlet 处理失败
         * @throws IOException 下游读写失败
         */
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                FilterChain filterChain) throws ServletException, IOException {
            RequestLocalContextHolder.remove();
            try {
                filterChain.doFilter(request, response);
            }
            finally {
                RequestLocalContextHolder.remove();
            }
        }

    }

}
