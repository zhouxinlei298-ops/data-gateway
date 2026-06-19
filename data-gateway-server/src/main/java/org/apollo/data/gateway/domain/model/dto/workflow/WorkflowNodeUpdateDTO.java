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
 * 工作流节点更新DTO。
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
@Schema(description = "工作流节点更新DTO")
public class WorkflowNodeUpdateDTO implements Serializable {

    private static final long serialVersionUID = -8186314569126590528L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "工作流ID")
    private Long workflowId;

    @Schema(description = "节点编码")
    private String nodeKey;

    @Schema(description = "节点名称")
    private String nodeName;

    @Schema(description = "节点类型：START/TASK/GATEWAY/END")
    private String nodeType;

    @Schema(description = "源API模型编码")
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    private String sourceModelName;

    @Schema(description = "运行模式：SYNC/ASYNC")
    private String runMode;

    @Schema(description = "重试策略JSON")
    private String retryPolicy;

    @Schema(description = "超时时间，单位秒")
    private Integer timeoutSeconds;

    @Schema(description = "失败策略：STOP/CONTINUE/COMPENSATE")
    private String failStrategy;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;
}
