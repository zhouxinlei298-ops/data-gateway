package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowNodeUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeVO;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;

import java.util.List;

/**
 * 工作流节点服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowNodeService {

    /**
     * 工作流节点分页查询。
     */
    Page<WorkflowNodeVO> page(Page<WorkflowNode> page, WorkflowNodeDTO dto);

    /**
     * 工作流节点列表查询。
     */
    List<WorkflowNodeVO> list(WorkflowNodeDTO dto);

    /**
     * 工作流节点详情查询。
     */
    WorkflowNodeVO getById(Long id);

    /**
     * 新增工作流节点。
     */
    boolean save(WorkflowNodeSaveDTO saveDTO);

    /**
     * 修改工作流节点。
     */
    boolean updateById(WorkflowNodeUpdateDTO updateDTO);

    /**
     * 删除工作流节点。
     */
    boolean deleteById(Long id);
}
