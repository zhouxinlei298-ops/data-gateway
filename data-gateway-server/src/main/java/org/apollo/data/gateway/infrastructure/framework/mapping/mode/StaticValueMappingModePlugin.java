package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;
import org.springframework.stereotype.Component;

@Component
public class StaticValueMappingModePlugin extends AbstractMappingModePlugin {

    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.STATIC_VALUE;
    }

    @Override
    public Object initialValue(Object sourceValue,
                               MappingExecutionContext context,
                               MappingFieldStep step,
                               ValueComposerResolver valueComposerResolver) {
        return step.getStaticValue();
    }

    @Override
    protected void applyModeFields(TaskFieldMappingDTO source, FieldMapping target) {
        ArgumentAssert.notEmpty(source.getStaticValue(), "固定值不能为空");
        target.setStaticValue(source.getStaticValue());
        target.setValueMappingId(null);
    }
}
