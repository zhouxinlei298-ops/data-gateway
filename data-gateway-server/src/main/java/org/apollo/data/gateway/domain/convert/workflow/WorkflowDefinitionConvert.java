package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowDefinitionVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流定义转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowDefinitionConvert {

    WorkflowDefinitionConvert INSTANCE = Mappers.getMapper(WorkflowDefinitionConvert.class);

    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionDTO dto);

    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionSaveDTO dto);

    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionUpdateDTO dto);

    WorkflowDefinitionVO convertWorkflowDefinitionVo(WorkflowDefinition entity);

    List<WorkflowDefinitionVO> convertWorkflowDefinitionVoList(List<WorkflowDefinition> list);

    Page<WorkflowDefinitionVO> convertWorkflowDefinitionVoPage(Page<WorkflowDefinition> page);
}
