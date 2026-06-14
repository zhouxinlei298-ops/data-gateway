package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

/**
 * <p>
 * 单个字段映射步骤的预览追踪结果。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Getter
@Builder
public class MappingTrace {

    private final String sourceFieldPath;
    private final String targetCode;
    private final Object sourceValue;
    private final Object finalValue;
    private final boolean conditionMatched;
    private final boolean defaultApplied;
    private final boolean composeApplied;
    private final boolean valueMappingApplied;
    private final boolean typeConversionApplied;
    private final boolean mapped;
    private final String skipReason;
    private final String errorMessage;
}
