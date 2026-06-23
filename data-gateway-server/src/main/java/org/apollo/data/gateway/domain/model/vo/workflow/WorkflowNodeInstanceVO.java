package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 工作流任务节点实例VO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流任务节点实例VO")
public class WorkflowNodeInstanceVO implements Serializable {

    private static final long serialVersionUID = -8696129929600477554L;

    private Long id;
    private String tenantId;
    private String workflowInstanceId;
    private String nodeKey;
    private String nodeName;
    private String nodeType;
    private String sourceModelCode;
    private String sourceModelName;
    private String taskId;
    private List<Long> transformTaskInstanceIds;
    private Long currentTransformTaskInstanceId;
    private String status;
    private String failStrategy;
    private String retryPolicy;
    private List<String> dependsOnNodeKeys;
    private Map<String, Object> input;
    private Map<String, Object> output;
    private String errorCode;
    private String errorMessage;
    private Integer retryCount;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Schema(description = "状态名称")
    public String getStatusName() {
        return WorkflowStatusEnum.getDesc(status);
    }

    @Schema(description = "节点类型名称")
    public String getNodeTypeName() {
        return WorkflowNodeTypeEnum.getDesc(nodeType);
    }
}
