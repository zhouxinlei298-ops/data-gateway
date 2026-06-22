package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTaskNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowTaskNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;

import java.util.List;

/**
 * 工作流任务节点服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowTaskNodeService {

    /**
     * 工作流任务节点分页查询
     *
     * @param page 分页入参
     * @param dto  工作流任务节点DTO分页查询对象
     * @return Page<WorkflowNodeVO>
     */
    Page<WorkflowTaskNodeVO> page(Page<WorkflowTaskNode> page, WorkflowTaskNodeDTO dto);

    /**
     * 工作流任务节点列表查询
     *
     * @param dto 工作流任务节点DTO查询对象
     * @return List<WorkflowNodeVO>
     */
    List<WorkflowTaskNodeVO> list(WorkflowTaskNodeDTO dto);

    /**
     * 工作流任务节点详情查询
     *
     * @param id id
     * @return WorkflowNodeVO
     */
    WorkflowTaskNodeVO getById(Long id);

    /**
     * 新增工作流任务节点
     *
     * @param saveDTO 工作流任务节点新增对象
     * @return boolean
     */
    boolean save(WorkflowTaskNodeSaveDTO saveDTO);

    /**
     * 修改工作流任务节点
     *
     * @param updateDTO 工作流任务节点修改对象
     * @return boolean
     */
    boolean updateById(WorkflowTaskNodeUpdateDTO updateDTO);

    /**
     * 删除工作流任务节点
     *
     * @param id id
     * @return boolean
     */
    boolean deleteById(Long id);
}
