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
 * 工作流触发规则更新DTO。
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
@Schema(description = "工作流触发规则更新DTO")
public class WorkflowTriggerUpdateDTO implements Serializable {

    private static final long serialVersionUID = 9121281179763586461L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "触发类型：API_MODEL/EVENT/MANUAL")
    private String triggerType;

    @Schema(description = "源应用ID")
    private String sourceAppId;

    @Schema(description = "源模型编码")
    private String sourceModelCode;

    @Schema(description = "触发节点编码")
    private String triggerNodeKey;

    @Schema(description = "业务标识编码")
    private String businessKeyCode;

    @Schema(description = "业务标识名称")
    private String businessKeyName;

    @Schema(description = "业务标识取值表达式")
    private String businessKeyExpr;

    @Schema(description = "业务对象名称取值表达式")
    private String businessNameExpr;

    @Schema(description = "匹配条件")
    private String matchCondition;

    @Schema(description = "优先级")
    private Integer priority;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
