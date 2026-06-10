package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

/**
 * 字段插件管线预执行结果。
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
