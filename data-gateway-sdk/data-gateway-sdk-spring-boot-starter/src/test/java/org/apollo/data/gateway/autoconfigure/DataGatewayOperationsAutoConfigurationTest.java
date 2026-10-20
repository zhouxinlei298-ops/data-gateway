package org.apollo.data.gateway.autoconfigure;

import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.client.HttpDataGatewayOperations;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spring Boot 2 数据网关操作自动装配测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class DataGatewayOperationsAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(DataGatewayOperationsAutoConfiguration.class));

    /**
     * 验证可根据 {@code apollo.data-gateway} 配置创建操作对象。
     */
    @Test
    void createsOperationsFromApolloDataGatewayProperties() {
        contextRunner
            .withPropertyValues("apollo.data-gateway.url=http://127.0.0.1:8090",
                    "apollo.data-gateway.connect-timeout=2000", "apollo.data-gateway.read-timeout=3000",
                    "apollo.data-gateway.registered-clients[0].app-id=client-a",
                    "apollo.data-gateway.registered-clients[0].tenant-id=tenant-a",
                    "apollo.data-gateway.registered-clients[0].sm4-key=sm4-key",
                    "apollo.data-gateway.registered-clients[0].sm4-iv=sm4-iv",
                    "apollo.data-gateway.registered-clients[0].algorithm=SM4",
                    "apollo.data-gateway.registered-clients[0].apis[0].code=api-a",
                    "apollo.data-gateway.registered-clients[0].apis[0].encryption.enabled=true",
                    "apollo.data-gateway.registered-clients[0].apis[0].encryption.type=SM4",
                    "apollo.data-gateway.registered-clients[0].apis[0].encryption.algorithm-name=SM4/CBC/PKCS5PADDING",
                    "apollo.data-gateway.registered-clients[0].signature.app-key=client-key",
                    "apollo.data-gateway.registered-clients[0].signature.secret=client-secret")
            .run(context -> {
                assertThat(context).hasSingleBean(DataGatewayOperations.class);
                assertThat(context.getBean(DataGatewayOperations.class)).isInstanceOf(HttpDataGatewayOperations.class);
                assertThat(PlatformSecurityContextHolder.get("client-a").getTenantId()).isEqualTo("tenant-a");
                assertThat(PlatformSecurityContextHolder.getRegisteredClient("client-a").getSignature().getAlgorithm())
                    .isEqualTo("SPARK1-HMAC-SHA256");
                assertThat(PlatformSecurityContextHolder.getRegisteredClient("client-a").getSignature().getAppKey())
                    .isEqualTo("client-key");
                assertThat(PlatformSecurityContextHolder.getRegisteredClient("client-a").getSignature().getSecret())
                    .isEqualTo("client-secret");
                assertThat(PlatformSecurityContextHolder.getRegisteredClient("client-a")
                    .getApis()
                    .get(0)
                    .getEncryption()
                    .getAlgorithmName()).isEqualTo("SM4/CBC/PKCS5PADDING");
            });
    }

    /**
     * 验证未配置网关地址时不创建操作对象。
     */
    @Test
    void doesNotCreateOperationsWithoutUrl() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DataGatewayOperations.class));
    }

    /**
     * 验证注册组件可通过公开生命周期接口获取，且上下文关闭后不残留客户端配置。
     */
    @Test
    void registersAndClearsClientsThroughPublicLifecycleContract() {
        contextRunner
            .withPropertyValues("apollo.data-gateway.url=http://127.0.0.1:8090",
                    "apollo.data-gateway.registered-clients[0].app-id=lifecycle-client",
                    "apollo.data-gateway.registered-clients[0].tenant-id=lifecycle-tenant")
            .run(context -> {
                InitializingBean initializer = context.getBean("registeredClientInitializer", InitializingBean.class);
                assertThat(initializer).isInstanceOf(DisposableBean.class);
                assertThat(PlatformSecurityContextHolder.get("lifecycle-client").getTenantId())
                    .isEqualTo("lifecycle-tenant");
            });
        assertThat(PlatformSecurityContextHolder.configs()).isEmpty();
    }

    /**
     * 新版地址为空白时，仍可使用旧版平台地址创建客户端。
     */
    @Test
    void fallsBackToLegacyUrlWhenApolloUrlIsBlank() {
        contextRunner.withPropertyValues("apollo.data-gateway.url= ", "platform.url=http://legacy.test:8090")
            .run(context -> assertThat(context).hasSingleBean(DataGatewayOperations.class));
    }

    /**
     * 不存在任何有效地址时，工厂方法应明确拒绝创建客户端。
     */
    @Test
    void rejectsBlankUrlWithoutLegacyFallback() {
        org.springframework.mock.env.MockEnvironment environment = new org.springframework.mock.env.MockEnvironment()
            .withProperty("apollo.data-gateway.url", " ")
            .withProperty("platform.url", " ");
        org.springframework.beans.factory.support.DefaultListableBeanFactory factory = new org.springframework.beans.factory.support.DefaultListableBeanFactory();
        org.assertj.core.api.Assertions
            .assertThatThrownBy(() -> new DataGatewayOperationsAutoConfiguration().dataGatewayOperations(
                    new DataGatewayOperationsProperties(), environment,
                    factory.getBeanProvider(com.fasterxml.jackson.databind.ObjectMapper.class),
                    factory.getBeanProvider(org.springframework.web.client.RestOperations.class)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("数据网关地址不能为空");
    }

}
