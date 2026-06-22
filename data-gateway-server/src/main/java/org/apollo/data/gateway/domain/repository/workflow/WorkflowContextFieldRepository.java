package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

import java.util.List;

/**
 * <p>
 * 工作流上下文字段仓储
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:46:18
 * @version 1.0
 */
public interface WorkflowContextFieldRepository extends IService<WorkflowContextField> {

    /**
     * 根据工作流ID查询上下文字段列表（带缓存）
     *
     * @param workflowId 工作流ID
     * @return List<WorkflowContextField>
     */
    List<WorkflowContextField> listByWorkflowId(Long workflowId);

    /**
     * 清除指定工作流的上下文字段列表缓存
     *
     * @param workflowId 工作流ID
     */
    void clearListCache(Long workflowId);
}
