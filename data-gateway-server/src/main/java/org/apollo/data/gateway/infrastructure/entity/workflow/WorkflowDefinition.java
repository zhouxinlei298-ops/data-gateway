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
 * 通用工作流定义。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_workflow_definition")
@Schema(description = "通用工作流定义")
public class WorkflowDefinition implements Serializable {

    private static final long serialVersionUID = -776449618613805149L;

    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "工作流唯一标识")
    @TableField("workflow_key")
    private String workflowKey;

    @Schema(description = "工作流名称")
    @TableField("workflow_name")
    private String workflowName;

    @Schema(description = "业务类型")
    @TableField("biz_type")
    @EchoField(ref = "bizTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "workflowBizType")
    private String bizType;

    @Schema(description = "业务类型名称")
    @TableField(exist = false)
    private String bizTypeName;

    @Schema(description = "工作流版本")
    @TableField("version")
    private Integer version;

    @Schema(description = "是否启用编排连线")
    @TableField("orchestration_enabled")
    private Boolean orchestrationEnabled;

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
