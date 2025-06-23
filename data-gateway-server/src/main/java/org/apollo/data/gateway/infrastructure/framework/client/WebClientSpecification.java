package org.apollo.data.gateway.infrastructure.framework.client;

import org.springframework.cloud.context.named.NamedContextFactory;

import java.util.Arrays;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-23 09:01:53
 */
public class WebClientSpecification implements NamedContextFactory.Specification {

    private final String name;

    private final Class<?>[] configuration;

    public WebClientSpecification(String name, Class<?>[] configuration) {
        this.name = name;
        this.configuration = configuration;
    }

    @Override
    public String toString() {
        return "WebClientSpecification{" +
                "name='" + name + '\'' +
                ", configuration=" + Arrays.toString(configuration) +
                '}';
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Class<?>[] getConfiguration() {
        return configuration;
    }
}
