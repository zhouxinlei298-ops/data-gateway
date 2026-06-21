package org.apollo.data.gateway.application.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

/**
 * 工作流触发规则服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowTriggerService extends WorkflowCrudService<
        WorkflowTrigger,
        WorkflowTriggerDTO,
        WorkflowTriggerSaveDTO,
        WorkflowTriggerUpdateDTO,
        WorkflowTriggerVO> {

    WorkflowTriggerVO getByWorkflowId(Long workflowId);
}
