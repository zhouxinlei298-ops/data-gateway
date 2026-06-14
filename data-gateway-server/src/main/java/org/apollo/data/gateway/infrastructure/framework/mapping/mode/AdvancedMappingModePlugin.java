package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;
import org.springframework.stereotype.Component;

@Component
public class AdvancedMappingModePlugin extends AbstractMappingModePlugin {

    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.ADVANCED;
    }

    @Override
    public Object initialValue(Object sourceValue,
                               MappingExecutionContext context,
                               MappingFieldStep step,
                               ValueComposerResolver valueComposerResolver) {
        if (step.getComposeRule() == null) {
            return sourceValue;
        }
        return valueComposerResolver.compose(context, step);
    }
}
