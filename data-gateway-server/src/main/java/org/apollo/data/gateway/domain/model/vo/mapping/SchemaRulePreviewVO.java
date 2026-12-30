package org.apollo.data.gateway.domain.model.vo.mapping;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * 结构规则模板预览结果
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Schema(description = "结构规则模板预览结果")
public record SchemaRulePreviewVO(
        @Schema(description = "渲染出的结构规则 JSON") String definition,
        @Schema(description = "定义的 SHA-256") String definitionHash,
        @Schema(description = "一句话说明") String summary,
        @Schema(description = "是否通过校验") boolean valid,
        @Schema(description = "未通过时的原因") String message) {
}
