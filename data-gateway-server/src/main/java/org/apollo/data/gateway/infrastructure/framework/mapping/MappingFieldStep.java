package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * <p>
 * 单个字段映射运行步骤，保留源字段 fieldPath 与目标字段元数据。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Getter
@Builder
public class MappingFieldStep implements Serializable {

    @Serial
    private static final long serialVersionUID = 610508020041493414L;

    private final String sourceFieldPath;
    private final String targetCode;
    private final String targetTypeCode;
    private final boolean required;
    private final String mappingMode;
    private final String staticValue;
    private final String defaultValue;
    private final Map<String, String> valueMapping;
    private final MappingConditionRule conditionRule;
    private final DefaultValueRule defaultValueRule;
    private final ComposeRule composeRule;
    private final TypeConversionRule typeConversionRule;
}
