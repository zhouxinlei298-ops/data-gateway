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

    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerDTO dto);

    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerSaveDTO dto);

    WorkflowTrigger convertWorkflowTrigger(WorkflowTriggerUpdateDTO dto);

    WorkflowTriggerVO convertWorkflowTriggerVo(WorkflowTrigger entity);

    List<WorkflowTriggerVO> convertWorkflowTriggerVoList(List<WorkflowTrigger> list);

    Page<WorkflowTriggerVO> convertWorkflowTriggerVoPage(Page<WorkflowTrigger> page);
}
