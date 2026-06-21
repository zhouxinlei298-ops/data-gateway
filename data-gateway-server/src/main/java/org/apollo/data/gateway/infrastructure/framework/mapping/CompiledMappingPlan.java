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
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Getter
@Builder
public class CompiledMappingPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = -4434533911547115377L;

    /**
     * 字段映射配置 ID。
     */
    private final Long mappingId;

    /**
     * 编译期能力标记：当前计划包含可复用规则或需要插件语义的映射模式。
     * 执行器已统一走插件管线，该标记仅用于诊断和兼容测试断言。
     */
    private final boolean pluginMappingEnabled;

    /**
     * 按保存顺序编译出的字段映射执行步骤。
     */
    private final List<MappingFieldStep> steps;
}
