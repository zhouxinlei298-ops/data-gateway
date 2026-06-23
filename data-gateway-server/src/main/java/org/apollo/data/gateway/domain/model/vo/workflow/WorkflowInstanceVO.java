package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowStatusEnum;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 工作流实例VO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流实例VO")
public class WorkflowInstanceVO implements Serializable {

    private static final long serialVersionUID = -2512061049360691934L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;

    @Schema(description = "工作流标识")
    private String workflowKey;

    @Schema(description = "工作流版本号", example = "1")
    private Integer workflowVersion;

    @Schema(description = "业务类型编码")
    private String bizType;

    @Schema(description = "业务类型名称")
    private String bizTypeName;

    @Schema(description = "业务标识编码")
    private String businessKeyCode;

    @Schema(description = "业务标识名称")
    private String businessKeyName;

    @Schema(description = "业务标识值")
    private String businessKeyValue;

    @Schema(description = "业务对象名称")
    private String businessObjectName;

    @Schema(description = "工作流上下文数据")
    private Map<String, Object> contextData;

    @Schema(description = "实例状态：RUNNING/SUCCESS/FAILED")
    private String status;

    @Schema(description = "当前执行节点编码")
    private String currentNodeKey;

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
