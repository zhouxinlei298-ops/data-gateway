package org.apollo.data.gateway.infrastructure.framework.client;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import reactor.netty.resources.ConnectionProvider;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 全局共享连接池持有者测试（性能优化 T5）。
 * <p>
 * 验收项：所有 WebClient 共享同一 ConnectionProvider（同一持有者实例）；
 * 热更新事件以新参数重建并销毁命名子上下文；无关配置变化不触发重建；
 * 开关关闭回退默认池（现状行为）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class GatewayConnectionProviderHolderTest {

    private WebClientNamedContextFactory mockFactory() {
        WebClientNamedContextFactory factory = mock(WebClientNamedContextFactory.class);
        when(factory.getContextNames()).thenReturn(Set.of("http://target-1:8080", "http://target-2:8080"));
        return factory;
    }

    @Test
    void holderExposesSingleSharedProviderWhenEnabled() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, mockFactory(), new SimpleMeterRegistry());

        ConnectionProvider first = holder.current();
        ConnectionProvider second = holder.current();

        assertThat(first).isNotNull();
        // 同一持有者：所有 WebClient 装配取到同一 provider 实例
        assertThat(second).isSameAs(first);
    }

    @Test
    void holderReturnsNullWhenPoolSwitchDisabled() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        properties.getPool().setEnabled(false);
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, mockFactory(), new SimpleMeterRegistry());

        assertThat(holder.current()).isNull();
    }

    @Test
    void poolPropertyChangeRebuildsProviderAndDestroysNamedContexts() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        WebClientNamedContextFactory factory = mockFactory();
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, factory, new SimpleMeterRegistry());
        ConnectionProvider before = holder.current();

        holder.onApplicationEvent(new EnvironmentChangeEvent(Set.of("webclient.pool.maxConnections")));

        assertThat(holder.current()).isNotNull().isNotSameAs(before);
        verify(factory).destroy();
    }

    @Test
    void unrelatedPropertyChangeDoesNotRebuild() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        WebClientNamedContextFactory factory = mockFactory();
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, factory, new SimpleMeterRegistry());
        ConnectionProvider before = holder.current();

        holder.onApplicationEvent(new EnvironmentChangeEvent(Set.of("webclient.connect-timeout")));

        assertThat(holder.current()).isSameAs(before);
        verify(factory, never()).destroy();
    }

    @Test
    void hotDisableClearsProviderAndDestroysNamedContexts() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        WebClientNamedContextFactory factory = mockFactory();
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, factory, new SimpleMeterRegistry());
        assertThat(holder.current()).isNotNull();

        properties.getPool().setEnabled(false);
        holder.onApplicationEvent(new EnvironmentChangeEvent(Set.of("webclient.pool.enabled")));

        assertThat(holder.current()).isNull();
        verify(factory).destroy();
    }
}
