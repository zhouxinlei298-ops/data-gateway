package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowEdgeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowEdgeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

import java.util.List;

/**
 * 工作流节点连线服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowEdgeService {

    /**
     * 工作流节点连线分页查询。
     */
    Page<WorkflowEdgeVO> page(Page<WorkflowEdge> page, WorkflowEdgeDTO dto);

    /**
     * 工作流节点连线列表查询。
     */
    List<WorkflowEdgeVO> list(WorkflowEdgeDTO dto);

    /**
     * 工作流节点连线详情查询。
     */
    WorkflowEdgeVO getById(Long id);

    /**
     * 新增工作流节点连线。
     */
    boolean save(WorkflowEdgeSaveDTO saveDTO);

    /**
     * 修改工作流节点连线。
     */
    boolean updateById(WorkflowEdgeUpdateDTO updateDTO);

    /**
     * 删除工作流节点连线。
     */
    boolean deleteById(Long id);
}
