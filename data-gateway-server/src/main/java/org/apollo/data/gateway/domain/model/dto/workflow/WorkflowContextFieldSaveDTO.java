package org.apollo.data.gateway.domain.model.dto.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 工作流上下文字段保存DTO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "工作流上下文字段保存DTO")
public class WorkflowContextFieldSaveDTO implements Serializable {

    private static final long serialVersionUID = -5837796691608322142L;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "字段编码")
    private String fieldKey;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型")
    private String fieldType;

    @Schema(description = "取值表达式")
    private String sourceExpr;

    @Schema(description = "提取来源")
    private String extractSource;

    @Schema(description = "是否必填")
    private Boolean requiredFlag;

    @Schema(description = "是否可搜索")
    private Boolean searchable;

    @Schema(description = "是否敏感字段")
    private Boolean sensitiveFlag;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
