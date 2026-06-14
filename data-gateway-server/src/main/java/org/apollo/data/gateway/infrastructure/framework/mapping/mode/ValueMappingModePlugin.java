package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.springframework.stereotype.Component;

@Component
public class ValueMappingModePlugin extends AbstractMappingModePlugin {

    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.VALUE_MAPPING;
    }

    @Override
    protected void applyModeFields(TaskFieldMappingDTO source, FieldMapping target) {
        ArgumentAssert.notNull(source.getValueMappingId(), "值映射规则ID不能为空");
        target.setStaticValue(null);
        target.setValueMappingId(source.getValueMappingId());
    }
}
