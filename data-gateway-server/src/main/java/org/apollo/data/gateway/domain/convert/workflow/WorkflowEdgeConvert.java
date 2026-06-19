package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流节点连线转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowEdgeConvert {

    WorkflowEdgeConvert INSTANCE = Mappers.getMapper(WorkflowEdgeConvert.class);

    WorkflowEdge convertWorkflowEdge(WorkflowEdgeDTO dto);

    WorkflowEdge convertWorkflowEdge(WorkflowEdgeSaveDTO dto);

    WorkflowEdge convertWorkflowEdge(WorkflowEdgeUpdateDTO dto);

    WorkflowEdgeVO convertWorkflowEdgeVo(WorkflowEdge entity);

    List<WorkflowEdgeVO> convertWorkflowEdgeVoList(List<WorkflowEdge> list);

    Page<WorkflowEdgeVO> convertWorkflowEdgeVoPage(Page<WorkflowEdge> page);
}
