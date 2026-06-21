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

    /**
     * 根据源API模型编码查询引用它的触发规则列表
     *
     * @param modelCode 源API模型编码
     * @return List<WorkflowTrigger>
     */
    List<WorkflowTrigger> listByApiModel(String modelCode);

    /**
     * 根据工作流ID查询触发规则
     *
     * @param workflowId 工作流ID
     * @return WorkflowTrigger
     */
    WorkflowTrigger getByWorkflowId(Long workflowId);

    /**
     * 清除当前租户的触发规则列表缓存
     */
    void clearTriggerListCache();
}
