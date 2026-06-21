package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * <p>
 * 单个字段映射运行步骤，是 {@link FieldMapping} 编译后的执行期模型。
 * 与旧 {@code DataFieldMapping} 不同，本类不再描述 resolver 入参，而是直接承载插件管线需要的取值模式、
 * 目标字段信息和已解析规则配置。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Getter
@Builder
public class MappingFieldStep implements Serializable {

    @Serial
    private static final long serialVersionUID = 610508020041493414L;

    /**
     * 源字段路径，例如 {@code /user/name}。静态值模式运行时可以不读取该路径。
     */
    private final String sourceFieldPath;

    /**
     * 目标字段编码或点号路径，例如 {@code userName}、{@code files.fileName}。
     */
    private final String targetFieldCode;

    /**
     * 目标字段类型，来自目标字段定义，用于目标结构组装和数组子字段判断。
     * 取值范围为 {@link FieldTypeEnum#getCode()}。
     */
    private final String targetFieldType;

    /**
     * 目标字段是否必填。插件管线在最终值缺失时据此抛出字段级缺失异常。
     */
    private final boolean required;

    /**
     * 字段取值模式编码，对应 {@link MappingModeEnum}，决定初始值来源和可执行规则能力。
     */
    private final String mappingMode;

    /**
     * 静态值模式的固定取值，只在 {@link MappingModeEnum#STATIC_VALUE} 下作为初始值使用。
     */
    private final String staticValue;

    /**
     * 值映射模式的源值到目标值字典，只在当前模式支持值映射时执行。
     */
    private final Map<String, String> valueMapping;

    /**
     * 条件规则。条件不匹配时当前字段步骤跳过，不写入目标字段。
     */
    private final MappingConditionRule conditionRule;

    /**
     * 默认值规则。当前字段值为空且模式允许默认值规则时执行。
     */
    private final DefaultValueRule defaultValueRule;

    /**
     * 合成规则。用于从多个源字段生成当前目标字段值。
     */
    private final ComposeRule composeRule;

    /**
     * 类型转换规则。字段最终写入前按该规则做格式或类型标准化。
     */
    private final TypeConversionRule typeConversionRule;
}
