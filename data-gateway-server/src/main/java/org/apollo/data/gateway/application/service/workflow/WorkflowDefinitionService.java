package org.apollo.data.gateway.application.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;

/**
 * 工作流定义服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowDefinitionService extends WorkflowCrudService<
        WorkflowDefinition,
        WorkflowDefinitionDTO,
        WorkflowDefinitionSaveDTO,
        WorkflowDefinitionUpdateDTO,
        WorkflowDefinitionVO> {

    WorkflowConfigValidateVO validateConfig(Long workflowId);
}
