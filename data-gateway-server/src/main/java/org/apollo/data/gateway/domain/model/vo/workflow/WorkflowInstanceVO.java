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

    private Long id;
    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "工作流实例ID")
    private String workflowInstanceId;
    
    @Schema(description = "工作流标识")
    private String workflowKey;
    private Integer workflowVersion;
    private String bizType;
    private String bizTypeName;
    private String businessKeyCode;
    private String businessKeyName;
    private String businessKeyValue;
    private String businessObjectName;
    private Map<String, Object> contextData;
    private String status;
    private String currentNodeKey;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Schema(description = "状态名称")
    public String getStatusName() {
        return WorkflowStatusEnum.getDesc(status);
    }
}
