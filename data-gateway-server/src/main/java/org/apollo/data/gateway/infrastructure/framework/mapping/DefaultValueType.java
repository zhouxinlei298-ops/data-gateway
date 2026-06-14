package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * <p>
 * 默认值来源类型。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
public enum DefaultValueType {
    /**
     * 兼容现有目标字段配置的 defaultValue，经 DataFieldMapping.defaultValue 传入运行期。
     */
    FIELD_MAPPING,
    /**
     * 扩展规则中显式配置的静态默认值。
     */
    STATIC,
    /**
     * 扩展规则中从受控配置命名空间读取的默认值。
     */
    CONFIG,
    /**
     * 扩展规则中的白名单表达式默认值，不开放任意 SpEL。
     */
    EXPRESSION
}
