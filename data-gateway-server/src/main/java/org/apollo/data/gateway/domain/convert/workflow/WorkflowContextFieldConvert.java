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

    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldDTO dto);

    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldSaveDTO dto);

    WorkflowContextField convertWorkflowContextField(WorkflowContextFieldUpdateDTO dto);

    WorkflowContextFieldVO convertWorkflowContextFieldVo(WorkflowContextField entity);

    List<WorkflowContextFieldVO> convertWorkflowContextFieldVoList(List<WorkflowContextField> list);

    Page<WorkflowContextFieldVO> convertWorkflowContextFieldVoPage(Page<WorkflowContextField> page);
}
