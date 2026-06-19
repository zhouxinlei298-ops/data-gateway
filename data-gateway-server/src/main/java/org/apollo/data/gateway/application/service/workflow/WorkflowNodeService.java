package org.apollo.data.gateway.application.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;

/**
 * 工作流节点服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowNodeService extends WorkflowCrudService<
        WorkflowNode,
        WorkflowNodeDTO,
        WorkflowNodeSaveDTO,
        WorkflowNodeUpdateDTO,
        WorkflowNodeVO> {
}
