package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 结构规则模板预览与占用检查入参
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
@Data
@Accessors(chain = true)
@Schema(description = "结构规则模板预览与占用检查入参")
public class SchemaRuleTemplatePreviewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "模板主键，编辑态占用检查时排除自身")
    private Long id;

    @Schema(description = "模板编码")
    private String templateCode;

    @Schema(description = "模板名称")
    private String templateName;

    @Schema(description = "结构规则种类")
    private String schemaKind;

    @Schema(description = "模板类型")
    private String skeletonType;

    @Schema(description = "槽位取值 JSON")
    private String skeletonConfig;

    @Schema(description = "仅检查编码与名称占用，不渲染")
    private Boolean checkOnly;
}
