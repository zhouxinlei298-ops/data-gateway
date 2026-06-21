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

    /**
     * 工作流定义查询DTO转换为WorkflowDefinition
     *
     * @param dto 工作流定义查询DTO对象
     * @return WorkflowDefinition
     */
    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionDTO dto);

    /**
     * 工作流定义保存对象转换为WorkflowDefinition
     *
     * @param dto 工作流定义保存对象
     * @return WorkflowDefinition
     */
    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionSaveDTO dto);

    /**
     * 工作流定义更新对象转换为WorkflowDefinition
     *
     * @param dto 工作流定义更新对象
     * @return WorkflowDefinition
     */
    WorkflowDefinition convertWorkflowDefinition(WorkflowDefinitionUpdateDTO dto);

    /**
     * WorkflowDefinition转换为WorkflowDefinitionVO
     *
     * @param entity 工作流定义实体对象
     * @return WorkflowDefinitionVO
     */
    WorkflowDefinitionVO convertWorkflowDefinitionVo(WorkflowDefinition entity);

    /**
     * WorkflowDefinition列表转换为WorkflowDefinitionVO列表
     *
     * @param list 工作流定义列表
     * @return List<WorkflowDefinitionVO>
     */
    List<WorkflowDefinitionVO> convertWorkflowDefinitionVoList(List<WorkflowDefinition> list);

    /**
     * WorkflowDefinition分页对象转换为WorkflowDefinitionVO分页对象
     *
     * @param page 工作流定义分页对象
     * @return Page<WorkflowDefinitionVO>
     */
    Page<WorkflowDefinitionVO> convertWorkflowDefinitionVoPage(Page<WorkflowDefinition> page);
}
