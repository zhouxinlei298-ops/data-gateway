package org.apollo.data.gateway.infrastructure.framework.mapping.mode;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingModeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.plugin.compose.ValueComposerResolver;
import org.springframework.stereotype.Component;

/**
 * <p>
 * 静态值取值模式插件。
 * 字段初始值来自字段映射上的 staticValue，不读取源字段值。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Component
public class StaticValueMappingModePlugin extends AbstractMappingModePlugin {

    /**
     * 返回该插件负责的映射模式。
     *
     * @return STATIC_VALUE 模式
     */
    @Override
    public MappingModeEnum mode() {
        return MappingModeEnum.STATIC_VALUE;
    }

    /**
     * 返回字段映射上配置的静态值作为初始值。
     *
     * @param sourceValue           已读取的源值，静态值模式下不会使用
     * @param context               当前映射执行上下文
     * @param step                  当前目标字段的编译后映射步骤
     * @param valueComposerResolver 字段合成解析器
     * @return 字段静态值
     */
    @Override
    public Object initialValue(Object sourceValue,
                               MappingExecutionContext context,
                               MappingFieldStep step,
                               ValueComposerResolver valueComposerResolver) {
        return step.getStaticValue();
    }

    /**
     * 清洗静态值模式字段，并保留 staticValue。
     *
     * @param source 字段映射保存请求
     * @param target 待写入的字段映射实体
     */
    @Override
    protected void applyModeFields(TaskFieldMappingDTO source, FieldMapping target) {
        ArgumentAssert.notEmpty(source.getStaticValue(), "固定值不能为空");
        target.setStaticValue(source.getStaticValue());
        target.setValueMappingId(null);
    }
}
