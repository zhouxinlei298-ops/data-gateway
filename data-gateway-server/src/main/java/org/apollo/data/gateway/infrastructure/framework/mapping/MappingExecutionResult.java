package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.List;

/**
 * <p>
 * 带追踪信息的映射执行结果。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public record MappingExecutionResult(Object body, List<MappingTrace> traces) {
}
