package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

import java.util.List;

/**
 * 工作流节点连线仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowEdgeRepository extends IService<WorkflowEdge> {

    List<WorkflowEdge> listByWorkflowId(Long workflowId);

    void clearListCache(Long workflowId);
}
