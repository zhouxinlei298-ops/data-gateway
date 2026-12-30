package org.apollo.data.gateway.domain.model.vo.mapping;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 结构规则模板的引用清单
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Schema(description = "结构规则模板的引用清单")
public record SchemaRuleReferencesVO(
        @Schema(description = "引用该模板的源资源") List<SchemaRuleReferenceVO> sources,
        @Schema(description = "引用该模板的目标资源") List<SchemaRuleReferenceVO> targets,
        @Schema(description = "引用该模板的任务") List<SchemaRuleReferenceVO> tasks,
        @Schema(description = "引用总数") long total) {
}
