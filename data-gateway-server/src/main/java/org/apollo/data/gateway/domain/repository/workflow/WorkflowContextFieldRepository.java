package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

import java.util.List;

/**
 * 工作流上下文字段仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowContextFieldRepository extends IService<WorkflowContextField> {

    List<WorkflowContextField> listByWorkflowId(Long workflowId);

    void clearListCache(Long workflowId);
}
