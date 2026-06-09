package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.List;

/**
 * 带追踪信息的映射执行结果。
 */
public record MappingExecutionResult(Object body, List<MappingTrace> traces) {
}
