package org.apollo.data.gateway.domain.repository.workflow;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

import java.util.List;

/**
 * 工作流触发规则仓储。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowTriggerRepository extends IService<WorkflowTrigger> {

    List<WorkflowTrigger> listByApiModel(String modelCode);

    WorkflowTrigger getByWorkflowId(Long workflowId);

    void clearTriggerListCache();
}
