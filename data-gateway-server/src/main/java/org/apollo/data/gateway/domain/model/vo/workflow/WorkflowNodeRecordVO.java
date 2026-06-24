package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工作流节点业务记录VO。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流节点业务记录VO")
public class WorkflowNodeRecordVO implements Serializable {

    private static final long serialVersionUID = 3721954891101267431L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;

    @Schema(description = "节点编码")
    private String nodeKey;

    @Schema(description = "节点名称")
    private String nodeName;

    @Schema(description = "节点类型")
    private String nodeType;

    @Schema(description = "工作流任务节点实例ID")
    private Long workflowNodeInstanceId;

    @Schema(description = "转换任务实例ID")
    private Long taskInstanceId;

    @Schema(description = "状态：RUNNING/SUCCESS/FAILED/SKIPPED")
    private String status;

    @Schema(description = "异常码")
    private String errorCode;

    @Schema(description = "异常信息")
    private String errorMessage;

    @Schema(description = "开始时间")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    private LocalDateTime finishedAt;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @Schema(description = "状态名称")
    public String getStatusName() {
        return WorkflowStatusEnum.getDesc(status);
    }
}
