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
 * <p>
 * 受控配置默认值插件。
 * 仅允许读取 gateway.mapping.defaults.* 命名空间下的简单 key。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class ConfigDefaultValuePlugin implements DefaultValuePlugin {

    static final String DEFAULT_VALUE_CONFIG_PREFIX = "gateway.mapping.defaults.";
    private static final Pattern SIMPLE_KEY_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    private final Environment environment;

    /**
     * 创建配置默认值插件。
     *
     * @param environment Spring 配置环境，仅允许读取受控默认值命名空间
     */
    public ConfigDefaultValuePlugin(Environment environment) {
        this.environment = environment;
    }

    /**
     * 判断该插件是否支持指定默认值规则。
     *
     * @param rule 默认值规则
     * @return 默认值类型为 CONFIG 时返回 true
     */
    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null && rule.getType() == DefaultValueType.CONFIG;
    }

    /**
     * 从受控配置命名空间读取默认值，并按目标字段类型转换成运行期值。
     *
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 配置解析后的默认值
     * @throws IllegalArgumentException 当 key 非法或配置不存在时抛出
     */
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
        return DataMappingRequestResolver.parseDefaultValue(configValue, step.getTargetFieldType());
    }
}
