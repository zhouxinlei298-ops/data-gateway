package org.apollo.data.gateway.infrastructure.framework.client;

import org.springframework.cloud.context.named.NamedContextFactory;

import java.util.Arrays;

/**
 * WebClient 规格定义，用于描述一个命名 WebClient 实例的配置信息。
 * <p>
 * 实现 Spring Cloud 的 {@link NamedContextFactory.Specification} 接口，
 * 每个规格包含一个名称（用于标识 WebClient 实例）和一组配置类
 * （用于定制该实例所属子上下文的 Bean 定义）。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-23 09:01:53
 */
public class WebClientSpecification implements NamedContextFactory.Specification {

    /**
     * WebClient 实例的名称标识，对应目标服务的名称
     */
    private final String name;

    /**
     * 用于该 WebClient 子上下文的 Spring 配置类数组
     */
    private final Class<?>[] configuration;

    /**
     * 构造 WebClient 规格实例。
     *
     * @param name          WebClient 实例的名称标识，通常为目标服务的名称
     * @param configuration 用于该 WebClient 子上下文的 Spring 配置类数组
     */
    public WebClientSpecification(String name, Class<?>[] configuration) {
        this.name = name;
        this.configuration = configuration;
    }

    /**
     * 返回规格的字符串表示，包含名称和配置类信息。
     *
     * @return 包含 name 和 configuration 的字符串描述
     */
    @Override
    public String toString() {
        return "WebClientSpecification{" +
                "name='" + name + '\'' +
                ", configuration=" + Arrays.toString(configuration) +
                '}';
    }

    /**
     * 获取 WebClient 实例的名称标识。
     *
     * @return 名称标识字符串
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * 获取用于该 WebClient 子上下文的配置类数组。
     *
     * @return Spring 配置类数组
     */
    @Override
    public Class<?>[] getConfiguration() {
        return configuration;
    }
}
