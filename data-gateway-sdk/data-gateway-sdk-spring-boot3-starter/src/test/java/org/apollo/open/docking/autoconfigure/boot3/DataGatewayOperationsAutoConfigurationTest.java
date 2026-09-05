package org.apollo.open.docking.autoconfigure.boot3;

import org.apollo.open.docking.client.DataGatewayOperations;
import org.apollo.open.docking.client.HttpDataGatewayOperations;
import org.apollo.open.docking.client.DataGatewayHttpException;
import org.apollo.open.docking.config.PlatformSecurityContextHolder;
import org.apollo.open.docking.entity.DR;
import org.apollo.open.docking.entity.OpenApiBasicRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Spring Boot 3 数据网关操作自动装配与 HTTP 兼容性测试。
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

    /**
     * 验证默认 HTTP 模板可在 Spring 6 环境下正常调用数据网关。
     */
    @Test
    void defaultRestTemplateExecutesWithSpring6() {
        RestTemplate restTemplate = HttpDataGatewayOperations.defaultRestTemplate(100, 100);
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("http://127.0.0.1:8090/sms/sendVerificationCode?mobile=13800138000&smsType=REGISTER"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":\"ok\"}",
                        MediaType.APPLICATION_JSON));

        DataGatewayOperations operations = new HttpDataGatewayOperations(
                "http://127.0.0.1:8090",
                HttpDataGatewayOperations.defaultObjectMapper(),
                restTemplate);
        DR<String> response = operations.sendVerificationCode("13800138000", "REGISTER");

        assertThat(response.getResult()).isEqualTo("ok");
        server.verify();
    }

    /**
     * 验证 Spring 6 HTTP 错误会被转换为 SDK 异常。
     */
    @Test
    void mapsSpring6HttpErrors() {
        RestTemplate restTemplate = HttpDataGatewayOperations.defaultRestTemplate(100, 100);
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("http://127.0.0.1:8090/openapi/pushData"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        DataGatewayOperations operations = new HttpDataGatewayOperations(
                "http://127.0.0.1:8090",
                HttpDataGatewayOperations.defaultObjectMapper(),
                restTemplate);

        assertThatThrownBy(() -> operations.pushData("app", new OpenApiBasicRequest()))
                .isInstanceOf(DataGatewayHttpException.class)
                .hasMessageContaining("HTTP 500");
        server.verify();
    }
}
