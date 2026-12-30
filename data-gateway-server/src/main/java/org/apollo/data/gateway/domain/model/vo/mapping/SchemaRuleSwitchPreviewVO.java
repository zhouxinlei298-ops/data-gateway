package org.apollo.data.gateway.domain.model.vo.mapping;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 结构规则模板切换引用预览
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Schema(description = "结构规则模板切换引用预览")
public record SchemaRuleSwitchPreviewVO(
        @Schema(description = "源模板当前的引用清单") SchemaRuleReferencesVO references,
        @Schema(description = "两个模板的定义是否相同") boolean sameDefinition,
        @Schema(description = "源模板的一句话说明") String sourceSummary,
        @Schema(description = "目标模板的一句话说明") String targetSummary) {
}
