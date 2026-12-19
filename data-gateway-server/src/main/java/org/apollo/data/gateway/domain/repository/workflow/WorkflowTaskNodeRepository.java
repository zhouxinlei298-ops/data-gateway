package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;

import java.util.List;

/**
 * 工作流任务节点仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowTaskNodeRepository extends IService<WorkflowTaskNode> {

    /**
     * 根据工作流ID和节点编码查询工作流任务节点
     *
     * @param workflowId 工作流ID
     * @param nodeKey    节点编码
     * @return WorkflowNode
     */
    WorkflowTaskNode getByWorkflowIdAndNodeKey(Long workflowId, String nodeKey);

    /**
     * 根据工作流ID查询节点列表（带缓存）
     *
     * @param workflowId 工作流ID
     * @return List<WorkflowNode>
     */
    List<WorkflowTaskNode> listByWorkflowId(Long workflowId);

    /**
     * 删除指定工作流的全部任务节点（含禁用节点）
     *
     * @param workflowId 工作流ID
     */
    void deleteByWorkflowId(Long workflowId);

    /**
     * 清除指定工作流的节点列表缓存
     *
     * @param workflowId 工作流ID
     */
    void clearListCache(Long workflowId);
}
