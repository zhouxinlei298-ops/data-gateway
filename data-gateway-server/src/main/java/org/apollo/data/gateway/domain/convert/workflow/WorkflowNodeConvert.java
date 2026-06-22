package org.apollo.data.gateway.domain.convert.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 工作流任务节点转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowNodeConvert {

    WorkflowNodeConvert INSTANCE = Mappers.getMapper(WorkflowNodeConvert.class);

    /**
     * 工作流任务节点查询DTO转换为WorkflowNode
     *
     * @param dto 工作流任务节点查询DTO对象
     * @return WorkflowNode
     */
    WorkflowTaskNode convertWorkflowNode(WorkflowTaskNodeDTO dto);

    /**
     * 工作流任务节点保存对象转换为WorkflowNode
     *
     * @param dto 工作流任务节点保存对象
     * @return WorkflowNode
     */
    WorkflowTaskNode convertWorkflowNode(WorkflowTaskNodeSaveDTO dto);

    /**
     * 工作流任务节点更新对象转换为WorkflowNode
     *
     * @param dto 工作流任务节点更新对象
     * @return WorkflowNode
     */
    WorkflowTaskNode convertWorkflowNode(WorkflowTaskNodeUpdateDTO dto);

    /**
     * WorkflowNode转换为WorkflowNodeVO
     *
     * @param entity 工作流任务节点实体对象
     * @return WorkflowNodeVO
     */
    WorkflowTaskNodeVO convertWorkflowNodeVo(WorkflowTaskNode entity);

    /**
     * WorkflowNode列表转换为WorkflowNodeVO列表
     *
     * @param list 工作流任务节点列表
     * @return List<WorkflowNodeVO>
     */
    List<WorkflowTaskNodeVO> convertWorkflowNodeVoList(List<WorkflowTaskNode> list);

    /**
     * WorkflowNode分页对象转换为WorkflowNodeVO分页对象
     *
     * @param page 工作流任务节点分页对象
     * @return Page<WorkflowNodeVO>
     */
    Page<WorkflowTaskNodeVO> convertWorkflowNodeVoPage(Page<WorkflowTaskNode> page);
}
