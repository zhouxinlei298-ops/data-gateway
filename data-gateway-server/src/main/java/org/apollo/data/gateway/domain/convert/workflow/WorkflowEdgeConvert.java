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
 * 工作流任务节点连线转换类。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowEdgeConvert {

    WorkflowEdgeConvert INSTANCE = Mappers.getMapper(WorkflowEdgeConvert.class);

    /**
     * 工作流任务节点连线查询DTO转换为WorkflowEdge
     *
     * @param dto 工作流任务节点连线查询DTO对象
     * @return WorkflowEdge
     */
    WorkflowEdge convertWorkflowEdge(WorkflowEdgeDTO dto);

    /**
     * 工作流任务节点连线保存对象转换为WorkflowEdge
     *
     * @param dto 工作流任务节点连线保存对象
     * @return WorkflowEdge
     */
    WorkflowEdge convertWorkflowEdge(WorkflowEdgeSaveDTO dto);

    /**
     * 工作流任务节点连线更新对象转换为WorkflowEdge
     *
     * @param dto 工作流任务节点连线更新对象
     * @return WorkflowEdge
     */
    WorkflowEdge convertWorkflowEdge(WorkflowEdgeUpdateDTO dto);

    /**
     * WorkflowEdge转换为WorkflowEdgeVO
     *
     * @param entity 工作流任务节点连线实体对象
     * @return WorkflowEdgeVO
     */
    WorkflowEdgeVO convertWorkflowEdgeVo(WorkflowEdge entity);

    /**
     * WorkflowEdge列表转换为WorkflowEdgeVO列表
     *
     * @param list 工作流任务节点连线列表
     * @return List<WorkflowEdgeVO>
     */
    List<WorkflowEdgeVO> convertWorkflowEdgeVoList(List<WorkflowEdge> list);

    /**
     * WorkflowEdge分页对象转换为WorkflowEdgeVO分页对象
     *
     * @param page 工作流任务节点连线分页对象
     * @return Page<WorkflowEdgeVO>
     */
    Page<WorkflowEdgeVO> convertWorkflowEdgeVoPage(Page<WorkflowEdge> page);
}
