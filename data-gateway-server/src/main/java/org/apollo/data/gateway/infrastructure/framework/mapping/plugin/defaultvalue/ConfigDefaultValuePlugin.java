package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 受控配置默认值插件。
 * <p>
 * 仅允许读取 gateway.mapping.defaults.* 命名空间下的简单 key。
 */
@Component
public class ConfigDefaultValuePlugin implements DefaultValuePlugin {

    static final String DEFAULT_VALUE_CONFIG_PREFIX = "gateway.mapping.defaults.";
    private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    private final Environment environment;

    public ConfigDefaultValuePlugin(Environment environment) {
        this.environment = environment;
    }

    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null && rule.getType() == DefaultValueType.CONFIG;
    }

    @Override
    public Object provide(MappingExecutionContext context, MappingFieldStep step) {
        String key = step.getDefaultValueRule().getKey();
        if (key == null || !SIMPLE_KEY_PATTERN.matcher(key).matches()) {
            throw new IllegalArgumentException("不允许读取默认值配置: " + key);
        }
        String propertyKey = DEFAULT_VALUE_CONFIG_PREFIX + key;
        String configValue = environment.getProperty(propertyKey);
        if (configValue == null) {
            throw new IllegalArgumentException("默认值配置不存在: " + propertyKey);
        }
        return DataMappingRequestResolver.parseDefaultValue(configValue, step.getTargetTypeCode());
    }
}
