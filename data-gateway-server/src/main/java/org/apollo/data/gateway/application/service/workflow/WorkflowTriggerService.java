package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

import java.util.List;

/**
 * 工作流触发规则服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowTriggerService {

    /**
     * 工作流触发规则分页查询。
     */
    Page<WorkflowTriggerVO> page(Page<WorkflowTrigger> page, WorkflowTriggerDTO dto);

    /**
     * 工作流触发规则列表查询。
     */
    List<WorkflowTriggerVO> list(WorkflowTriggerDTO dto);

    /**
     * 工作流触发规则详情查询。
     */
    WorkflowTriggerVO getById(Long id);

    /**
     * 根据工作流ID查询触发规则。
     */
    WorkflowTriggerVO getByWorkflowId(Long workflowId);

    /**
     * 新增工作流触发规则。
     */
    boolean save(WorkflowTriggerSaveDTO saveDTO);

    /**
     * 修改工作流触发规则。
     */
    boolean updateById(WorkflowTriggerUpdateDTO updateDTO);

    /**
     * 删除工作流触发规则。
     */
    boolean deleteById(Long id);
}
