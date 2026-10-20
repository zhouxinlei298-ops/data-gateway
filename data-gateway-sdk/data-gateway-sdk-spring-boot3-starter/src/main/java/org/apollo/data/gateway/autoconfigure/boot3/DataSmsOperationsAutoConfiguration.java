package org.apollo.data.gateway.autoconfigure.boot3;

import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.client.security.RequestSigner;
import org.apollo.data.gateway.client.DataSmsOperations;
import org.apollo.data.gateway.client.HttpDataGatewayOperations;
import org.apollo.data.gateway.client.HttpDataSmsOperations;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredTenant;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestOperations;

/**
 * Spring Boot 3 短信操作自动装配。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.data.gateway.client.DataSmsOperations
 */
@AutoConfiguration
@ConditionalOnClass({ DataSmsOperations.class, RestOperations.class })
@ConditionalOnExpression("!'${apollo.data-sms.url:}'.isEmpty()")
@ConditionalOnProperty(prefix = "apollo.data-sms", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(DataSmsOperationsProperties.class)
public class DataSmsOperationsAutoConfiguration {

    /**
     * 创建短信操作对象。
     *
     * @param properties 短信配置
     * @param environment Spring 环境
     * @param objectMapperProvider JSON 处理器提供者
     * @param restOperationsProvider HTTP 操作对象提供者
     * @return 短信操作对象
     */
    @Bean
    @ConditionalOnMissingBean(DataSmsOperations.class)
    public DataSmsOperations dataSmsOperations(DataSmsOperationsProperties properties, Environment environment,
            ObjectProvider<ObjectMapper> objectMapperProvider, ObjectProvider<RestOperations> restOperationsProvider) {
        String url = environment.getProperty("apollo.data-sms.url");
        if (!StringUtils.hasText(url)) {
            throw new IllegalArgumentException("短信服务地址不能为空");
        }
        return new HttpDataSmsOperations(url,
                objectMapperProvider.getIfAvailable(HttpDataGatewayOperations::defaultObjectMapper),
                restOperationsProvider.getIfAvailable(() -> HttpDataSmsOperations
                    .defaultRestTemplate(properties.getConnectTimeout(), properties.getReadTimeout())),
                resolveSmsSigner(environment));
    }

    /**
     * 短信独立装配时注册租户签名；网关装配已存在时由网关生命周期统一管理。
     *
     * @param environment Spring 环境
     * @return 客户端注册生命周期组件
     */
    @Bean
    @ConditionalOnExpression("'${apollo.data-gateway.url:}'.isEmpty() && '${platform.url:}'.isEmpty()")
    public InitializingBean smsTenantSignatureInitializer(Environment environment) {
        List<RegisteredTenant> registeredTenants = Binder.get(environment)
            .bind("apollo.data-sms.registered-tenants", Bindable.listOf(RegisteredTenant.class))
            .orElse(Collections.emptyList());
        return new RegisteredTenantContextInitializer(registeredTenants);
    }

    private RequestSigner resolveSmsSigner(Environment environment) {
        List<RegisteredTenant> registeredTenants = Binder.get(environment)
            .bind("apollo.data-sms.registered-tenants", Bindable.listOf(RegisteredTenant.class))
            .orElse(Collections.emptyList());
        boolean hasSignatureConfig = registeredTenants.stream()
            .anyMatch(tenant -> tenant.getSignature() != null);
        return hasSignatureConfig ? new RequestSigner() : null;
    }

    /**
     * 短信独立部署时的租户签名上下文生命周期。
     */
    private static final class RegisteredTenantContextInitializer implements InitializingBean, DisposableBean {

        private final List<RegisteredTenant> registeredTenants;

        private RegisteredTenantContextInitializer(List<RegisteredTenant> registeredTenants) {
            this.registeredTenants = registeredTenants;
        }

        @Override
        public void afterPropertiesSet() {
            PlatformSecurityContextHolder.clear();
            PlatformSecurityContextHolder.addAllTenants(registeredTenants);
        }

        @Override
        public void destroy() {
            PlatformSecurityContextHolder.clear();
        }

    }

}
