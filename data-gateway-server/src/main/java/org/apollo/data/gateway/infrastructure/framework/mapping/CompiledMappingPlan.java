package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 单个映射规则在请求运行期的编译结果。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Getter
@Builder
public class CompiledMappingPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = -4434533911547115377L;

    private final Long mappingId;
    private final boolean pluginMappingEnabled;
    private final List<MappingFieldStep> steps;
}
