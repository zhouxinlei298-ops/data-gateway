package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 值映射取值模式插件。
 * 保留值映射规则 ID，运行期由既有值映射逻辑处理枚举值转换。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class ValueMappingModePlugin extends AbstractMappingModePlugin {

    /**
     * 返回该插件负责的映射模式。
     *
     * @return VALUE_MAPPING 模式
     */
    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.VALUE_MAPPING;
    }

    /**
     * 清洗值映射模式字段，并保留 valueMappingId。
     *
     * @param source 字段映射保存请求
     * @param target 待写入的字段映射实体
     */
    @Override
    protected void applyModeFields(TaskFieldMappingDTO source, FieldMapping target) {
        ArgumentAssert.notNull(source.getValueMappingId(), "值映射规则ID不能为空");
        target.setStaticValue(null);
        target.setValueMappingId(source.getValueMappingId());
    }
}
