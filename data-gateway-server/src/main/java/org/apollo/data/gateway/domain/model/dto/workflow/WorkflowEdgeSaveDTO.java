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
 * 工作流节点连线保存DTO。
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
@Schema(description = "工作流节点连线保存DTO")
public class WorkflowEdgeSaveDTO implements Serializable {

    private static final long serialVersionUID = 5855184035448796935L;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "起始节点编码")
    private String fromNodeKey;

    @Schema(description = "目标节点编码")
    private String toNodeKey;

    @Schema(description = "条件表达式")
    private String conditionExpr;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
