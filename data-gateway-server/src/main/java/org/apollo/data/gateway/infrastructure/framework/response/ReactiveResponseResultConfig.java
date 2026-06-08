package org.apollo.data.gateway.infrastructure.framework.response;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Reactive 环境下响应结果自动包装配置
 * <p>
 * 仅在 WebFlux（REACTIVE）环境下激活，注册 {@link ReactiveResponseResultInterceptor} 和
 * {@link ReactiveResponseResultAnnotationAdvisor} 两个 Bean，对标注了 {@code @ResponseResult} 的
 * Controller 方法的返回值自动包装为统一的 {@code R<T>} 响应格式。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class ReactiveResponseResultConfig {

    /**
     * 注册响应结果拦截器 Bean
     *
     * @return 响应结果拦截器实例
     */
    @Bean
    public ReactiveResponseResultInterceptor reactiveResponseResultInterceptor() {
        return new ReactiveResponseResultInterceptor();
    }

    /**
     * 注册响应结果注解切面顾问 Bean
     *
     * @param reactiveResponseResultInterceptor 响应结果拦截器
     * @return 注解切面顾问实例，优先级为最高
     */
    @Bean
    public ReactiveResponseResultAnnotationAdvisor reactiveResponseResultAnnotationAdvisor(
            ReactiveResponseResultInterceptor reactiveResponseResultInterceptor) {
        return new ReactiveResponseResultAnnotationAdvisor(reactiveResponseResultInterceptor, Ordered.HIGHEST_PRECEDENCE);
    }
}
