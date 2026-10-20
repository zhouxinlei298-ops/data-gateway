package org.apollo.open.docking.autoconfigure.boot3;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.open.docking.client.DataGatewayOperations;
import org.apollo.open.docking.client.HttpDataGatewayOperations;
import org.apollo.open.docking.config.PlatformSecurityContextHolder;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestOperations;

/**
 * Spring Boot 3 数据网关操作自动装配配置。
 *
 * <p>当类路径存在相关类且 {@code apollo.data-gateway.url} 已配置时生效。
 */
@AutoConfiguration
@ConditionalOnClass({DataGatewayOperations.class, RestOperations.class})
@ConditionalOnProperty(prefix = "apollo.data-gateway", name = "url")
@EnableConfigurationProperties(DataGatewayOperationsProperties.class)
public class DataGatewayOperationsAutoConfiguration {

    /**
     * 创建已注册客户端初始化器。
     *
     * <p>将 {@code apollo.data-gateway.registered-clients} 绑定结果写入安全配置上下文。
     *
     * @param properties 数据网关配置属性
     * @return 已注册客户端初始化器
     */
    @Bean
    RegisteredClientInitializer registeredClientInitializer(DataGatewayOperationsProperties properties) {
        return new RegisteredClientInitializer(properties);
    }

    /**
     * 创建数据网关操作对象。
     *
     * <p>优先复用容器中的 {@link ObjectMapper} 与 {@link RestOperations}；不存在时使用 SDK 默认实现。
     *
     * @param properties 数据网关配置属性
     * @param objectMapperProvider JSON 处理器提供者
     * @param restOperationsProvider HTTP 操作对象提供者
     * @return 数据网关操作对象
     */
    @Bean
    @ConditionalOnMissingBean(DataGatewayOperations.class)
    public DataGatewayOperations dataGatewayOperations(DataGatewayOperationsProperties properties,
                                                       ObjectProvider<ObjectMapper> objectMapperProvider,
                                                       ObjectProvider<RestOperations> restOperationsProvider) {
        return new HttpDataGatewayOperations(
                properties.getUrl(),
                objectMapperProvider.getIfAvailable(HttpDataGatewayOperations::defaultObjectMapper),
                restOperationsProvider.getIfAvailable(() ->
                        HttpDataGatewayOperations.defaultRestTemplate(
                                properties.getConnectTimeout(), properties.getReadTimeout())));
    }

    /**
     * 已注册客户端配置初始化器。
     *
     * <p>当前上下文创建时以配置属性为准刷新静态上下文，上下文关闭时清理由本上下文管理的配置。
     */
    private static final class RegisteredClientInitializer implements InitializingBean, DisposableBean {

        private final DataGatewayOperationsProperties properties;

        /**
         * 创建已注册客户端初始化器。
         *
         * @param properties 数据网关配置属性
         */
        private RegisteredClientInitializer(DataGatewayOperationsProperties properties) {
            this.properties = properties;
        }

        /**
         * 刷新已注册客户端配置上下文。
         */
        @Override
        public void afterPropertiesSet() {
            PlatformSecurityContextHolder.clear();
            PlatformSecurityContextHolder.addAll(properties.getRegisteredClients());
        }

        /**
         * 清理已注册客户端配置上下文。
         */
        @Override
        public void destroy() {
            PlatformSecurityContextHolder.clear();
        }
    }
}
