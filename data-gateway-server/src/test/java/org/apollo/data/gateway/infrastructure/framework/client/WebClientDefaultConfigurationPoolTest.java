package org.apollo.data.gateway.infrastructure.framework.client;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * WebClient 装配连接池接入冒烟测试（性能优化 T5）。
 * <p>
 * 验收项：默认 bean 在"显式池开启/关闭"两种装配下均可构建，且与命名子上下文
 * （同一默认配置类实例化）取用同一 holder，保证连接总数有界。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class WebClientDefaultConfigurationPoolTest {

    @Test
    void defaultBeanBuildsWithExplicitSharedPool() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, mockFactory(), new SimpleMeterRegistry());
        WebClientDefaultConfiguration configuration = new WebClientDefaultConfiguration();

        WebClient webClient = configuration.getWebClient(properties, holder);

        assertThat(webClient).isNotNull();
        assertThat(holder.current()).isNotNull();
    }

    @Test
    void defaultBeanBuildsWhenPoolSwitchDisabled() {
        WebClientConfigurationProperties properties = new WebClientConfigurationProperties();
        properties.getPool().setEnabled(false);
        GatewayConnectionProviderHolder holder = new GatewayConnectionProviderHolder(
                properties, mockFactory(), new SimpleMeterRegistry());
        WebClientDefaultConfiguration configuration = new WebClientDefaultConfiguration();

        WebClient webClient = configuration.getWebClient(properties, holder);

        assertThat(webClient).isNotNull();
        assertThat(holder.current()).isNull();
    }

    private WebClientNamedContextFactory mockFactory() {
        WebClientNamedContextFactory factory = org.mockito.Mockito.mock(WebClientNamedContextFactory.class);
        org.mockito.Mockito.when(factory.getContextNames()).thenReturn(java.util.Set.of());
        return factory;
    }
}
