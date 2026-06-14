package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.defaultvalue;

import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.DefaultValueType;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.springframework.stereotype.Component;

/**
 * 静态默认值插件。
 * <p>
 * 同时承接现有 DataFieldMapping.defaultValue 和扩展规则 STATIC 默认值。
 */
@Component
public class StaticDefaultValuePlugin implements DefaultValuePlugin {

    @Override
    public boolean supports(DefaultValueRule rule) {
        return rule != null
                && (rule.getType() == DefaultValueType.FIELD_MAPPING || rule.getType() == DefaultValueType.STATIC);
    }

    @Override
    public Object provide(MappingExecutionContext context, MappingFieldStep step) {
        return DataMappingRequestResolver.parseDefaultValue(
                step.getDefaultValueRule() == null ? step.getDefaultValue() : step.getDefaultValueRule().getValue(),
                step.getTargetTypeCode());
    }
}
