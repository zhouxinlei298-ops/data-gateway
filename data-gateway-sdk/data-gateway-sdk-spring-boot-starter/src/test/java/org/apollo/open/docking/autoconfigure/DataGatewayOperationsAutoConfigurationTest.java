package org.apollo.open.docking.autoconfigure;

import org.apollo.open.docking.client.DataGatewayOperations;
import org.apollo.open.docking.client.HttpDataGatewayOperations;
import org.apollo.open.docking.config.PlatformSecurityContextHolder;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spring Boot 2 数据网关操作自动装配测试。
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
                .withPropertyValues(
                        "apollo.data-gateway.url=http://127.0.0.1:8090",
                        "apollo.data-gateway.connect-timeout=2000",
                        "apollo.data-gateway.read-timeout=3000",
                        "apollo.data-gateway.registered-clients[0].app-id=client-a",
                        "apollo.data-gateway.registered-clients[0].tenant-id=tenant-a",
                        "apollo.data-gateway.registered-clients[0].sm4-key=sm4-key",
                        "apollo.data-gateway.registered-clients[0].sm4-iv=sm4-iv",
                        "apollo.data-gateway.registered-clients[0].algorithm=SM4",
                        "apollo.data-gateway.registered-clients[0].apis[0].code=api-a",
                        "apollo.data-gateway.registered-clients[0].apis[0].encryption.enabled=true",
                        "apollo.data-gateway.registered-clients[0].apis[0].encryption.type=SM4",
                        "apollo.data-gateway.registered-clients[0].apis[0].encryption.algorithm-name=SM4/CBC/PKCS5PADDING",
                        "apollo.data-gateway.registered-clients[0].signature.algorithm=HMAC-SHA256",
                        "apollo.data-gateway.registered-clients[0].signature.key-version=2",
                        "apollo.data-gateway.registered-clients[0].signature.app-key=client-key",
                        "apollo.data-gateway.registered-clients[0].signature.secret=client-secret",
                        "apollo.data-gateway.registered-clients[0].signature.active-key-version=2",
                        "apollo.data-gateway.registered-clients[0].signature.keys[0].key-version=1",
                        "apollo.data-gateway.registered-clients[0].signature.keys[0].secret=0123456789abcdef0123456789abcdef",
                        "apollo.data-gateway.registered-clients[0].signature.keys[1].key-version=2",
                        "apollo.data-gateway.registered-clients[0].signature.keys[1].secret=fedcba9876543210fedcba9876543210")
                .run(context -> {
                    assertThat(context).hasSingleBean(DataGatewayOperations.class);
                    assertThat(context.getBean(DataGatewayOperations.class))
                            .isInstanceOf(HttpDataGatewayOperations.class);
                    assertThat(PlatformSecurityContextHolder.get("client-a").getTenantId())
                            .isEqualTo("tenant-a");
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getAlgorithm())
                            .isEqualTo("HMAC-SHA256");
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getKeyVersion())
                            .isEqualTo(2);
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getSecret())
                            .isEqualTo("client-secret");
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getActiveKeyVersion())
                            .isEqualTo(2);
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getKeys())
                            .hasSize(2);
                    assertThat(PlatformSecurityContextHolder.get("client-a").getSignature().getKeys().get(1)
                            .getSecret())
                            .isEqualTo("fedcba9876543210fedcba9876543210");
                    assertThat(PlatformSecurityContextHolder.get("client-a").getApis().get(0)
                            .getEncryption().getAlgorithmName())
                            .isEqualTo("SM4/CBC/PKCS5PADDING");
                });
    }

    /**
     * 验证未配置网关地址时不创建操作对象。
     */
    @Test
    void doesNotCreateOperationsWithoutUrl() {
        contextRunner.run(context ->
                assertThat(context).doesNotHaveBean(DataGatewayOperations.class));
    }

}
