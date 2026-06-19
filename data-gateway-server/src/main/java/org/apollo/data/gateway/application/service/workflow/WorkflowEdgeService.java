package org.apollo.data.gateway.application.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

/**
 * 工作流节点连线服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowEdgeService extends WorkflowCrudService<
        WorkflowEdge,
        WorkflowEdgeDTO,
        WorkflowEdgeSaveDTO,
        WorkflowEdgeUpdateDTO,
        WorkflowEdgeVO> {
}
