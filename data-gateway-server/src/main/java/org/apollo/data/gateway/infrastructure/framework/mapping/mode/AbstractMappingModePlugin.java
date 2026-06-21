package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleBindingSlot;

/**
 * <p>
 * 字段映射取值模式插件公共清洗逻辑。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public abstract class AbstractMappingModePlugin implements MappingModePlugin {

    @Override
    public FieldMapping sanitize(TaskFieldMappingDTO source, FieldMapping target) {
        ArgumentAssert.notNull(source.getSourceFieldId(), "源字段不能为空");
        ArgumentAssert.notNull(source.getTargetFieldId(), "目标字段不能为空");
        target.setSourceFieldId(source.getSourceFieldId());
        target.setTargetFieldId(source.getTargetFieldId());
        target.setMappingMode(mode().getCode());
        var supportedRuleTypes = capability().supportedRuleTypes();
        for (MappingRuleBindingSlot slot : MappingRuleBindingSlot.list()) {
            slot.setRuleId(target, supportedRuleTypes.contains(slot.ruleType()) ? slot.ruleId(source) : null);
        }
        applyModeFields(source, target);
        return target;
    }

    protected void applyModeFields(TaskFieldMappingDTO source, FieldMapping target) {
        target.setStaticValue(null);
        target.setValueMappingId(null);
    }
}
