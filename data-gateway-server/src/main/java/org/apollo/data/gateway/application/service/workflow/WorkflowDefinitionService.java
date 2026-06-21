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

    /**
     * 基于已存在的工作流定义创建新版本（草稿状态）。
     * 复制工作流定义、触发规则、节点、上下文字段、连线，version+1，status=false。
     *
     * @param workflowId 源工作流定义ID
     * @return 新版本工作流定义ID
     */
    Long createNewVersion(Long workflowId);
}
