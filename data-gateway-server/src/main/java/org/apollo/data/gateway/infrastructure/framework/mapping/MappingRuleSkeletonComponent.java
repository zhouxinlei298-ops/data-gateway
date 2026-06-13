package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 映射规则骨架前端组件类型。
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
