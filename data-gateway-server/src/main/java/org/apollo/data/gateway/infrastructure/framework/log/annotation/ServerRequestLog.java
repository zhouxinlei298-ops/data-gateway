package org.apollo.data.gateway.infrastructure.framework.log.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 服务端请求日志注解，用于WebFlux响应式环境下的请求日志记录。
 * 与MVC环境下的{@code @HttpRequestLog}相对应，适用于使用Mono/Flux的响应式Controller方法。
 * 被此注解标记的方法会通过AOP切面自动记录请求参数、响应结果、耗时等信息。
 *
 * @author zhouxinlei
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ServerRequestLog {

    /**
     * 是否启用请求日志记录。
     *
     * @return 默认为true，表示启用日志记录
     */
    boolean enabled() default true;

    /**
     * 日志分类标识，用于区分不同业务场景的请求日志。
     *
     * @return 分类名称，默认为空字符串
     */
    String value() default "";

    /**
     * 是否记录请求参数。
     *
     * @return 默认为true，表示记录请求参数
     */
    boolean request() default true;

    /**
     * 是否记录响应结果。
     *
     * @return 默认为false，表示不记录响应结果（避免响应体过大影响性能）
     */
    boolean response() default false;

    /**
     * 需要在日志记录中排除的参数类型。
     * 通常用于排除ServerWebExchange、ServerHttpRequest等非业务参数。
     *
     * @return 需排除的类数组，默认为空
     */
    Class<?>[] excludeClass() default {};
}
