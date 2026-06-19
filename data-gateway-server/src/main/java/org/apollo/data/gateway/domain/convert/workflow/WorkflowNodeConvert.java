package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流节点转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowNodeConvert {

    WorkflowNodeConvert INSTANCE = Mappers.getMapper(WorkflowNodeConvert.class);

    WorkflowNode convertWorkflowNode(WorkflowNodeDTO dto);

    WorkflowNode convertWorkflowNode(WorkflowNodeSaveDTO dto);

    WorkflowNode convertWorkflowNode(WorkflowNodeUpdateDTO dto);

    WorkflowNodeVO convertWorkflowNodeVo(WorkflowNode entity);

    List<WorkflowNodeVO> convertWorkflowNodeVoList(List<WorkflowNode> list);

    Page<WorkflowNodeVO> convertWorkflowNodeVoPage(Page<WorkflowNode> page);
}
