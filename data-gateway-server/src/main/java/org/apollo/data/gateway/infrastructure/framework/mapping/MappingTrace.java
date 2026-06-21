package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

/**
 * <p>
 * 单个字段映射步骤的预览追踪结果。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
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
    private final List<String> pluginNames;

    /**
     * 获取本字段实际执行过的插件标识列表。
     *
     * @return 插件标识列表，未执行插件时返回空列表
     */
    public List<String> getPluginNames() {
        return pluginNames == null ? Collections.emptyList() : List.copyOf(pluginNames);
    }
}
