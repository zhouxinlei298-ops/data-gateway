package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTriggerVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流触发规则转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowTriggerConvert {

    WorkflowTriggerConvert INSTANCE = Mappers.getMapper(WorkflowTriggerConvert.class);

    /**
     * 工作流触发规则查询DTO转换为WorkflowTrigger
     *
     * @param dto 工作流触发规则查询DTO对象
     * @return WorkflowTrigger
     */
    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerDTO dto);

    /**
     * 工作流触发规则保存对象转换为WorkflowTrigger
     *
     * @param dto 工作流触发规则保存对象
     * @return WorkflowTrigger
     */
    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerSaveDTO dto);

    /**
     * 工作流触发规则更新对象转换为WorkflowTrigger
     *
     * @param dto 工作流触发规则更新对象
     * @return WorkflowTrigger
     */
    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerUpdateDTO dto);

    /**
     * WorkflowTrigger转换为WorkflowTriggerVO
     *
     * @param entity 工作流触发规则实体对象
     * @return WorkflowTriggerVO
     */
    WorkflowTriggerVO convertWorkflowTriggerVo(WorkflowTrigger entity);

    /**
     * WorkflowTrigger列表转换为WorkflowTriggerVO列表
     *
     * @param list 工作流触发规则列表
     * @return List<WorkflowTriggerVO>
     */
    List<WorkflowTriggerVO> convertWorkflowTriggerVoList(List<WorkflowTrigger> list);

    /**
     * WorkflowTrigger分页对象转换为WorkflowTriggerVO分页对象
     *
     * @param page 工作流触发规则分页对象
     * @return Page<WorkflowTriggerVO>
     */
    Page<WorkflowTriggerVO> convertWorkflowTriggerVoPage(Page<WorkflowTrigger> page);
}
