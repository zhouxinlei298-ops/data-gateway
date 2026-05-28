package org.apollo.data.gateway.infrastructure.framework.response;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * WebFlux-only response result wrapping configuration.
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class ReactiveResponseResultConfig {

    @Bean
    public ReactiveResponseResultInterceptor reactiveResponseResultInterceptor() {
        return new ReactiveResponseResultInterceptor();
    }

    @Bean
    public ReactiveResponseResultAnnotationAdvisor reactiveResponseResultAnnotationAdvisor(
            ReactiveResponseResultInterceptor reactiveResponseResultInterceptor) {
        return new ReactiveResponseResultAnnotationAdvisor(reactiveResponseResultInterceptor, Ordered.HIGHEST_PRECEDENCE);
    }
}
