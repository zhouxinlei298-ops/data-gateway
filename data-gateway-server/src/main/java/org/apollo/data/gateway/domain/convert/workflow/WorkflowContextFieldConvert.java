package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowContextFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowContextFieldVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流上下文字段转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowContextFieldConvert {

    WorkflowContextFieldConvert INSTANCE = Mappers.getMapper(WorkflowContextFieldConvert.class);

    /**
     * 工作流上下文字段查询DTO转换为WorkflowContextField
     *
     * @param dto 工作流上下文字段查询DTO对象
     * @return WorkflowContextField
     */
    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldDTO dto);

    /**
     * 工作流上下文字段保存对象转换为WorkflowContextField
     *
     * @param dto 工作流上下文字段保存对象
     * @return WorkflowContextField
     */
    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldSaveDTO dto);

    /**
     * 工作流上下文字段更新对象转换为WorkflowContextField
     *
     * @param dto 工作流上下文字段更新对象
     * @return WorkflowContextField
     */
    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldUpdateDTO dto);

    /**
     * WorkflowContextField转换为WorkflowContextFieldVO
     *
     * @param entity 工作流上下文字段实体对象
     * @return WorkflowContextFieldVO
     */
    WorkflowContextFieldVO convertWorkflowContextFieldVo(WorkflowContextField entity);

    /**
     * WorkflowContextField列表转换为WorkflowContextFieldVO列表
     *
     * @param list 工作流上下文字段列表
     * @return List<WorkflowContextFieldVO>
     */
    List<WorkflowContextFieldVO> convertWorkflowContextFieldVoList(List<WorkflowContextField> list);

    /**
     * WorkflowContextField分页对象转换为WorkflowContextFieldVO分页对象
     *
     * @param page 工作流上下文字段分页对象
     * @return Page<WorkflowContextFieldVO>
     */
    Page<WorkflowContextFieldVO> convertWorkflowContextFieldVoPage(Page<WorkflowContextField> page);
}
