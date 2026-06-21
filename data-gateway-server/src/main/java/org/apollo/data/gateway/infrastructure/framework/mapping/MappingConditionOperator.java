package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * <p>
 * 条件映射操作符。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public enum MappingConditionOperator {
    EQ,
    NE,
    IN,
    NOT_IN,
    CONTAINS,
    NOT_CONTAINS,
    STARTS_WITH,
    ENDS_WITH,
    EMPTY,
    NOT_EMPTY
}
