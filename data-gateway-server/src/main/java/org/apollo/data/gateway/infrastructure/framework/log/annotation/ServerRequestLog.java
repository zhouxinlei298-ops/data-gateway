package org.apollo.data.gateway.infrastructure.framework.log.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * WebFlux server request log annotation.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ServerRequestLog {

    boolean enabled() default true;

    String value() default "";

    boolean request() default true;

    boolean response() default false;

    Class<?>[] excludeClass() default {};
}
