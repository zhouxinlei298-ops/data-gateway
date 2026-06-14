package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

/**
 * <p>
 * 字段插件管线预执行结果。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Getter
@Builder
public class MappingPluginResult {

    private final Object sourceValue;
    private final Object finalValue;
    private final boolean skipped;
    private final String skipReason;
    private final boolean defaultApplied;
    private final boolean valueMappingApplied;
    private final boolean composeApplied;
    private final boolean typeConversionApplied;
}
