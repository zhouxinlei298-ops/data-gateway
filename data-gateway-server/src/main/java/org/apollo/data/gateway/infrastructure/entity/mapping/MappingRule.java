package org.apollo.data.gateway.infrastructure.entity.mapping;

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
 * 映射通用规则。
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_mapping_rule")
@Schema(description = "映射通用规则")
public class MappingRule implements Serializable {

    private static final long serialVersionUID = 8621335911611609857L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "规则编码")
    @TableField("rule_code")
    private String ruleCode;

    @Schema(description = "规则名称")
    @TableField("rule_name")
    private String ruleName;

    @Schema(description = "规则类型：DEFAULT、CONDITION、COMPOSE、TYPE_CONVERSION")
    @TableField("rule_type")
    private String ruleType;

    @Schema(description = "来源模板ID")
    @TableField("source_template_id")
    private Long sourceTemplateId;

    @Schema(description = "规则配置JSON")
    @TableField("rule_config")
    private String ruleConfig;

    @Schema(description = "规则模板参数JSON")
    @TableField("template_params")
    private String templateParams;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
