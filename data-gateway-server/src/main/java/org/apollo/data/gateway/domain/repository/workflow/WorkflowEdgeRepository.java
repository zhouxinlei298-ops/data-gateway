package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

import java.util.List;

/**
 * 工作流任务节点连线仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowEdgeRepository extends IService<WorkflowEdge> {

    /**
     * 根据工作流ID查询节点连线列表（带缓存）
     *
     * @param workflowId 工作流ID
     * @return List<WorkflowEdge>
     */
    List<WorkflowEdge> listByWorkflowId(Long workflowId);

    /**
     * 删除指定工作流的全部节点连线（含禁用连线）
     *
     * @param workflowId 工作流ID
     */
    void deleteByWorkflowId(Long workflowId);

    /**
     * 清除指定工作流的节点连线列表缓存
     *
     * @param workflowId 工作流ID
     */
    void clearListCache(Long workflowId);
}
