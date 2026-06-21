package org.apollo.data.gateway.infrastructure.entity.workflow;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.github.sparkzxl.mybatis.echo.EchoField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流触发规则。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_trigger")
@Schema(description = "工作流触发规则")
public class WorkflowTrigger implements Serializable {

    private static final long serialVersionUID = -1302524933760461137L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "工作流ID")
    @TableField("workflow_id")
    private Long workflowId;

    @Schema(description = "触发类型：API_MODEL/EVENT/MANUAL")
    @TableField("trigger_type")
    @EchoField(ref = "triggerTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "workflowTriggerType")
    private String triggerType;

    @Schema(description = "触发类型名称")
    @TableField(exist = false)
    private String triggerTypeName;

    @Schema(description = "开始节点模型编码")
    @TableField("start_model_code")
    private String startModelCode;

    @Schema(description = "触发节点编码")
    @TableField("trigger_node_key")
    private String triggerNodeKey;

    @Schema(description = "业务标识编码")
    @TableField("business_key_code")
    private String businessKeyCode;

    @Schema(description = "业务标识名称")
    @TableField("business_key_name")
    private String businessKeyName;

    @Schema(description = "业务标识取值表达式")
    @TableField("business_key_expr")
    private String businessKeyExpr;

    @Schema(description = "业务对象名称取值表达式")
    @TableField("business_name_expr")
    private String businessNameExpr;

    @Schema(description = "匹配条件")
    @TableField("match_condition")
    private String matchCondition;

    @Schema(description = "优先级")
    @TableField("priority")
    private Integer priority;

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
