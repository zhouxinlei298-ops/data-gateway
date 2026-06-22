package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

import java.util.List;

/**
 * 工作流任务节点连线服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowEdgeService {

    /**
     * 工作流任务节点连线分页查询
     *
     * @param page 分页入参
     * @param dto  工作流任务节点连线DTO分页查询对象
     * @return Page<WorkflowEdgeVO>
     */
    Page<WorkflowEdgeVO> page(Page<WorkflowEdge> page, WorkflowEdgeDTO dto);

    /**
     * 工作流任务节点连线列表查询
     *
     * @param dto 工作流任务节点连线DTO查询对象
     * @return List<WorkflowEdgeVO>
     */
    List<WorkflowEdgeVO> list(WorkflowEdgeDTO dto);

    /**
     * 工作流任务节点连线详情查询
     *
     * @param id id
     * @return WorkflowEdgeVO
     */
    WorkflowEdgeVO getById(Long id);

    /**
     * 新增工作流任务节点连线
     *
     * @param saveDTO 工作流任务节点连线新增对象
     * @return boolean
     */
    boolean save(WorkflowEdgeSaveDTO saveDTO);

    /**
     * 修改工作流任务节点连线
     *
     * @param updateDTO 工作流任务节点连线修改对象
     * @return boolean
     */
    boolean updateById(WorkflowEdgeUpdateDTO updateDTO);

    /**
     * 删除工作流任务节点连线
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);
}
