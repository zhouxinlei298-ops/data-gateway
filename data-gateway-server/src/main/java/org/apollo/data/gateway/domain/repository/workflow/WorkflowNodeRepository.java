package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;

import java.util.List;

/**
 * 工作流节点仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowNodeRepository extends IService<WorkflowNode> {

    WorkflowNode getByWorkflowIdAndNodeKey(Long workflowId, String nodeKey);

    List<WorkflowNode> listByWorkflowId(Long workflowId);

    void clearListCache(Long workflowId);
}
