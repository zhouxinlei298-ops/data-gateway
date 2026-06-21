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
     * 工作流触发规则分页查询
     *
     * @param page 分页入参
     * @param dto  工作流触发规则DTO分页查询对象
     * @return Page<WorkflowTriggerVO>
     */
    Page<WorkflowTriggerVO> page(Page<WorkflowTrigger> page, WorkflowTriggerDTO dto);

    /**
     * 工作流触发规则列表查询
     *
     * @param dto 工作流触发规则DTO查询对象
     * @return List<WorkflowTriggerVO>
     */
    List<WorkflowTriggerVO> list(WorkflowTriggerDTO dto);

    /**
     * 工作流触发规则详情查询
     *
     * @param id id
     * @return WorkflowTriggerVO
     */
    WorkflowTriggerVO getById(Long id);

    /**
     * 根据工作流ID查询触发规则
     *
     * @param workflowId 工作流ID
     * @return WorkflowTriggerVO
     */
    WorkflowTriggerVO getByWorkflowId(Long workflowId);

    /**
     * 新增工作流触发规则
     *
     * @param saveDTO 工作流触发规则新增对象
     * @return boolean
     */
    boolean save(WorkflowTriggerSaveDTO saveDTO);

    /**
     * 修改工作流触发规则
     *
     * @param updateDTO 工作流触发规则修改对象
     * @return boolean
     */
    boolean updateById(WorkflowTriggerUpdateDTO updateDTO);

    /**
     * 删除工作流触发规则
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);
}
