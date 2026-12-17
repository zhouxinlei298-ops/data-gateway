package org.apollo.data.gateway.autoconfigure.boot3;

import java.util.Collections;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.client.DataGatewayOperations;
import org.apollo.data.gateway.client.HttpDataGatewayOperations;
import org.apollo.data.gateway.config.PlatformConfig;
import org.apollo.data.gateway.config.PlatformSecurityContextHolder;
import org.apollo.data.gateway.config.RegisteredTenant;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestOperations;

/**
 * Spring Boot 3 数据网关操作自动装配。
 *
 * <p>
 * 优先读取 {@code apollo.data-gateway}，兼容旧版 {@code platform.url} 和客户端列表配置。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.data.gateway.client.DataGatewayOperations
 */
@AutoConfiguration
@ConditionalOnClass({ DataGatewayOperations.class, RestOperations.class })
@ConditionalOnExpression("!'${apollo.data-gateway.url:}'.isEmpty() || !'${platform.url:}'.isEmpty()")
@EnableConfigurationProperties(DataGatewayOperationsProperties.class)
public class DataGatewayOperationsAutoConfiguration {

    /**
     * 创建客户端注册生命周期组件，兼容读取旧版平台配置。
     *
     * @param properties 网关地址、超时和客户端注册配置
     * @param environment 用于读取当前配置及旧版兼容配置的 Spring 环境
     * @param legacyPlatformProvider 旧版平台配置提供者，可不存在
     * @return 负责注册及清理客户端上下文的生命周期组件
     */
    @Bean
    public InitializingBean registeredClientInitializer(DataGatewayOperationsProperties properties,
            Environment environment, ObjectProvider<PlatformConfig> legacyPlatformProvider) {
        return new RegisteredClientInitializer(properties, environment, legacyPlatformProvider);
    }

    /**
     * 创建数据网关操作客户端，优先复用容器中的 JSON 映射器和 HTTP 客户端。
     *
     * @param properties 网关地址、超时和客户端注册配置
     * @param environment 用于读取当前配置及旧版兼容配置的 Spring 环境
     * @param objectMapperProvider 自定义 JSON 映射器提供者；未配置时使用 SDK 默认实现
     * @param restOperationsProvider 自定义 HTTP 客户端提供者；未配置时按超时设置创建默认实现
     * @return 数据网关 HTTP 操作客户端
     */
    @Bean
    @ConditionalOnMissingBean(DataGatewayOperations.class)
    public DataGatewayOperations dataGatewayOperations(DataGatewayOperationsProperties properties,
            Environment environment, ObjectProvider<ObjectMapper> objectMapperProvider,
            ObjectProvider<RestOperations> restOperationsProvider) {
        String url = environment.getProperty("apollo.data-gateway.url");
        if (!StringUtils.hasText(url)) {
            url = environment.getProperty("platform.url");
        }
        if (!StringUtils.hasText(url)) {
            throw new IllegalArgumentException("数据网关地址不能为空");
        }
        return new HttpDataGatewayOperations(url,
                objectMapperProvider.getIfAvailable(HttpDataGatewayOperations::defaultObjectMapper),
                restOperationsProvider.getIfAvailable(() -> HttpDataGatewayOperations
                    .defaultRestTemplate(properties.getConnectTimeout(), properties.getReadTimeout())));
    }

    /**
     * 客户端注册生命周期组件，在初始化时合并配置并在销毁时清理上下文。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    private static final class RegisteredClientInitializer implements InitializingBean, DisposableBean {

        private final DataGatewayOperationsProperties properties;

        private final Environment environment;

        private final ObjectProvider<PlatformConfig> legacyPlatformProvider;

        private RegisteredClientInitializer(DataGatewayOperationsProperties properties, Environment environment,
                ObjectProvider<PlatformConfig> legacyPlatformProvider) {
            this.properties = properties;
            this.environment = environment;
            this.legacyPlatformProvider = legacyPlatformProvider;
        }

        /**
         * 合并旧版 Bean、旧版属性和新版客户端列表，重建客户端上下文。
         */
        @Override
        public void afterPropertiesSet() {
            // 1. 先初始化旧版配置 Bean，避免其生命周期回调覆盖后续注册结果。
            PlatformConfig legacy = legacyPlatformProvider.getIfAvailable();
            // 2. 从旧版配置到新版配置依次注册，同一应用以新版配置为准。
            PlatformSecurityContextHolder.clear();
            if (legacy != null && legacy.getConfigs() != null) {
                PlatformSecurityContextHolder.addAll(legacy.getConfigs());
            }
            PlatformSecurityContextHolder.addAll(Binder.get(environment)
                .bind("platform.configs", Bindable.listOf(PlatformConfig.Config.class))
                .orElse(Collections.emptyList()));
            PlatformSecurityContextHolder.addAll(properties.getRegisteredClients());
            PlatformSecurityContextHolder.addAllTenants(Binder.get(environment)
                .bind("apollo.data-sms.registered-tenants", Bindable.listOf(RegisteredTenant.class))
                .orElse(Collections.emptyList()));
        }

        /**
         * 应用上下文关闭时清理静态注册，避免保留过期密钥及租户配置。
         */
        @Override
        public void destroy() {
            PlatformSecurityContextHolder.clear();
        }

    }

}
