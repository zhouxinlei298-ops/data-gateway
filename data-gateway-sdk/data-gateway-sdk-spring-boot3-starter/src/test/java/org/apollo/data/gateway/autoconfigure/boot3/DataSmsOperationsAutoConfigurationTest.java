package org.apollo.data.gateway.autoconfigure.boot3;

import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.client.DataSmsOperations;
import org.apollo.data.gateway.client.HttpDataSmsOperations;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.entity.SmsSendRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Spring Boot 3 短信操作自动装配测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class DataSmsOperationsAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(DataGatewayOperationsAutoConfiguration.class,
                DataSmsOperationsAutoConfiguration.class));

    @BeforeEach
    void clearClientContext() {
        PlatformSecurityContextHolder.clear();
    }

    /**
     * 验证可按独立地址创建短信操作对象。
     */
    @Test
    void createsSmsOperationsFromApolloDataSmsProperties() {
        contextRunner
            .withPropertyValues("apollo.data-sms.url=http://sms.test:8091", "apollo.data-sms.connect-timeout=1000",
                    "apollo.data-sms.read-timeout=2000")
            .run(context -> {
                assertThat(context).hasSingleBean(DataSmsOperations.class);
                assertThat(context.getBean(DataSmsOperations.class)).isInstanceOf(HttpDataSmsOperations.class);
                assertThat(context).doesNotHaveBean(DataGatewayOperations.class);
            });
    }

    /**
     * 验证网关与短信可使用不同地址并同时装配。
     */
    @Test
    void createsGatewayAndSmsOperationsWithIndependentUrls() {
        contextRunner
            .withPropertyValues("apollo.data-gateway.url=http://gateway.test:8090",
                    "apollo.data-sms.url=http://sms.test:8091")
            .run(context -> {
                assertThat(context).hasBean("dataGatewayOperations");
                assertThat(context).hasBean("dataSmsOperations");
            });
    }

    /**
     * 验证未配置短信地址时不创建短信操作对象。
     */
    @Test
    void doesNotCreateSmsOperationsWithoutUrl() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DataSmsOperations.class));
    }

    /**
     * 验证短信可显式关闭。
     */
    @Test
    void doesNotCreateDisabledSmsOperations() {
        contextRunner.withPropertyValues("apollo.data-sms.url=http://sms.test:8091", "apollo.data-sms.enabled=false")
            .run(context -> assertThat(context).doesNotHaveBean(DataSmsOperations.class));
    }

    /**
     * 验证已配置 V3 签名客户端时短信请求启用签名校验路径。
     */
    @Test
    void createsSigningSmsOperationsWhenSignatureClientConfigured() {
        contextRunner
            .withPropertyValues("apollo.data-sms.url=http://sms.test:8091",
                    "apollo.data-gateway.registered-clients[0].app-id=signed-sms",
                    "apollo.data-gateway.registered-clients[0].signature.app-key=signed-key",
                    "apollo.data-gateway.registered-clients[0].signature.secret=short")
            .run(context -> {
                assertThat(context).hasSingleBean(DataSmsOperations.class);
                assertThat(context).doesNotHaveBean(DataGatewayOperations.class);
                assertThatThrownBy(() -> context.getBean(DataSmsOperations.class)
                        .sendMessage("signed-sms", new SmsSendRequest()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid Spark Signature configuration");
            });
    }

}
