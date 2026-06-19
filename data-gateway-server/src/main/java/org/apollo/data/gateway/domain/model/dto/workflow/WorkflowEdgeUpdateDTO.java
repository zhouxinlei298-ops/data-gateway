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
 * 工作流节点连线更新DTO。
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
@Schema(description = "工作流节点连线更新DTO")
public class WorkflowEdgeUpdateDTO implements Serializable {

    private static final long serialVersionUID = 3855717808309104493L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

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
