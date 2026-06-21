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

    /**
     * 工作流节点查询DTO转换为WorkflowNode
     *
     * @param dto 工作流节点查询DTO对象
     * @return WorkflowNode
     */
    WorkflowNode convertWorkflowNode(WorkflowNodeDTO dto);

    /**
     * 工作流节点保存对象转换为WorkflowNode
     *
     * @param dto 工作流节点保存对象
     * @return WorkflowNode
     */
    WorkflowNode convertWorkflowNode(WorkflowNodeSaveDTO dto);

    /**
     * 工作流节点更新对象转换为WorkflowNode
     *
     * @param dto 工作流节点更新对象
     * @return WorkflowNode
     */
    WorkflowNode convertWorkflowNode(WorkflowNodeUpdateDTO dto);

    /**
     * WorkflowNode转换为WorkflowNodeVO
     *
     * @param entity 工作流节点实体对象
     * @return WorkflowNodeVO
     */
    WorkflowNodeVO convertWorkflowNodeVo(WorkflowNode entity);

    /**
     * WorkflowNode列表转换为WorkflowNodeVO列表
     *
     * @param list 工作流节点列表
     * @return List<WorkflowNodeVO>
     */
    List<WorkflowNodeVO> convertWorkflowNodeVoList(List<WorkflowNode> list);

    /**
     * WorkflowNode分页对象转换为WorkflowNodeVO分页对象
     *
     * @param page 工作流节点分页对象
     * @return Page<WorkflowNodeVO>
     */
    Page<WorkflowNodeVO> convertWorkflowNodeVoPage(Page<WorkflowNode> page);
}
