package org.apollo.data.gateway.domain.model.vo.workflow;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 工作流实例详情VO。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Data
@Accessors(chain = true)
@Schema(description = "工作流实例详情VO")
public class WorkflowInstanceDetailVO implements Serializable {

    private static final long serialVersionUID = 7506079770190445645L;

    @Schema(description = "工作流实例基本信息")
    private WorkflowInstanceVO instance;

    @Schema(description = "工作流任务节点实例列表")
    private List<WorkflowNodeInstanceVO> nodeInstances;
}
