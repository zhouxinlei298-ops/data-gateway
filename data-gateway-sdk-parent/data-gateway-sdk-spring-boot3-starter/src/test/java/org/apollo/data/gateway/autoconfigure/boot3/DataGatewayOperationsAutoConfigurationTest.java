package org.apollo.data.gateway.autoconfigure.boot3;

import org.apollo.data.gateway.client.DataGatewayHttpException;
import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.client.DataSmsOperations;
import org.apollo.data.gateway.client.HttpDataGatewayOperations;
import org.apollo.data.gateway.client.HttpDataSmsOperations;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.entity.DR;
import org.apollo.data.gateway.entity.OpenApiBasicRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Spring Boot 3 数据网关操作自动装配与 HTTP 兼容性测试。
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
     * 验证默认 HTTP 模板可在 Spring 6 环境下正常调用数据网关。
     */
    @Test
    void defaultRestTemplateExecutesWithSpring6() {
        RestTemplate restTemplate = HttpDataGatewayOperations.defaultRestTemplate(100, 100);
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        server.expect(requestTo("http://127.0.0.1:8090/sms/sendVerificationCode?mobile=13800138000&smsType=REGISTER"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"code\":200,\"message\":\"ok\",\"success\":true,\"result\":\"ok\"}",
                    MediaType.APPLICATION_JSON));

        DataSmsOperations operations = new HttpDataSmsOperations("http://127.0.0.1:8090",
                HttpDataSmsOperations.defaultObjectMapper(), restTemplate);
        DR<String> response = operations.sendVerificationCode("client-a", "13800138000", "REGISTER");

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
        server.expect(requestTo("http://127.0.0.1:8090" + DataGatewayOperations.EXCHANGE_DATA_V1_PATH))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withServerError());

        DataGatewayOperations operations = new HttpDataGatewayOperations("http://127.0.0.1:8090",
                HttpDataGatewayOperations.defaultObjectMapper(), restTemplate);

        assertThatThrownBy(() -> operations.exchangeDataV1("app", new OpenApiBasicRequest()))
            .isInstanceOf(DataGatewayHttpException.class)
            .hasMessageContaining("HTTP 500");
        server.verify();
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
