package org.apollo.open.docking.autoconfigure.boot3;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.open.docking.client.DataSmsOperations;
import org.apollo.open.docking.client.HttpDataGatewayOperations;
import org.apollo.open.docking.client.HttpDataSmsOperations;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestOperations;

/**
 * Spring Boot 3 短信操作自动装配。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.open.docking.client.DataSmsOperations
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
                    .defaultRestTemplate(properties.getConnectTimeout(), properties.getReadTimeout())));
    }

}
