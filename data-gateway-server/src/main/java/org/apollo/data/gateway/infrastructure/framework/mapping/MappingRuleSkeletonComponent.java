package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * <p>
 * 映射规则骨架前端组件类型。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public enum MappingRuleSkeletonComponent {
    INPUT("input"),
    NUMBER("number"),
    SELECT("select"),
    TEXTAREA("textarea"),
    TAGS("tags");

    private final String value;

    MappingRuleSkeletonComponent(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
