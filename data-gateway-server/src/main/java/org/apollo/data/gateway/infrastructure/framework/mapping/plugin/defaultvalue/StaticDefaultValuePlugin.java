package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 静态默认值插件。
 * 同时承接现有 DataFieldMapping.defaultValue 和扩展规则 STATIC 默认值。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Component
public class StaticDefaultValuePlugin implements DefaultValuePlugin {

    /**
     * 判断该插件是否支持指定默认值规则。
     *
     * @param rule 默认值规则
     * @return 静态默认值或字段映射兼容默认值时返回 true
     */
    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null
                && (rule.getType() == DefaultValueType.FIELD_MAPPING || rule.getType() == DefaultValueType.STATIC);
    }

    /**
     * 解析静态默认值，并按目标字段类型转换成运行期值。
     *
     * @param context 当前映射执行上下文
     * @param step    当前目标字段的编译后映射步骤
     * @return 解析后的默认值
     */
    @Override
    public Object provide(MappingExecutionContext context, MappingFieldStep step) {
        return DataMappingRequestResolver.parseDefaultValue(
                step.getDefaultValueRule() == null ? step.getDefaultValue() : step.getDefaultValueRule().getValue(),
                step.getTargetTypeCode());
    }
}
