package org.apollo.data.gateway.infrastructure.entity.workflow;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流上下文字段定义。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_context_field")
@Schema(description = "工作流上下文字段定义")
public class WorkflowContextField implements Serializable {

    private static final long serialVersionUID = -3326301874648467524L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "工作流ID")
    @TableField("workflow_id")
    private Long workflowId;

    @Schema(description = "字段编码")
    @TableField("field_key")
    private String fieldKey;

    @Schema(description = "字段名称")
    @TableField("field_name")
    private String fieldName;

    @Schema(description = "字段类型")
    @TableField("field_type")
    private String fieldType;

    @Schema(description = "取值表达式")
    @TableField("source_expr")
    private String sourceExpr;

    @Schema(description = "提取来源，默认SCHEMA_BODY")
    @TableField("extract_source")
    private String extractSource;

    @Schema(description = "是否必填")
    @TableField("required")
    private Boolean required;

    @Schema(description = "是否可搜索")
    @TableField("searchable")
    private Boolean searchable;

    @Schema(description = "是否敏感字段")
    @TableField("sensitive")
    private Boolean sensitive;

    @Schema(description = "默认值")
    @TableField("default_value")
    private String defaultValue;

    @Schema(description = "排序")
    @TableField("sort")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
