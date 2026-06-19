package org.apollo.data.gateway.application.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

/**
 * 工作流上下文字段服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowContextFieldService extends WorkflowCrudService<
        WorkflowContextField,
        WorkflowContextFieldDTO,
        WorkflowContextFieldSaveDTO,
        WorkflowContextFieldUpdateDTO,
        WorkflowContextFieldVO> {
}
