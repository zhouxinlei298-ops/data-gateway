package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceNodeQueryDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceDetailVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeInstanceVO;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowInstanceDocument;

import java.util.List;

/**
 * <p>
 * 工作流实例查询服务类
 * </p>
 * @author zhouxinlei
 * @since 2026-06-23 17:20:11
 * @version 1.0
 */
public interface WorkflowInstanceService {

    /**
     * 工作流实例分页列表查询
     *
     * @param page     分页参数
     * @param queryDTO 工作流实例查询DTO
     * @return Page<WorkflowInstanceVO>
     */
    Page<WorkflowInstanceVO> page(Page<WorkflowInstanceDocument> page, WorkflowInstanceQueryDTO queryDTO);

    /**
     * 工作流实例详情查询
     *
     * @param workflowInstanceId 工作流实例Id
     * @return WorkflowInstanceDetailVO
     */
    WorkflowInstanceDetailVO detail(String workflowInstanceId);

    /**
     * 工作流任务节点实例列表查询
     *
     * @param queryDTO 工作流实例查询DTO
     * @return List<WorkflowNodeInstanceVO>
     */
    List<WorkflowNodeInstanceVO> nodeList(WorkflowInstanceNodeQueryDTO queryDTO);
}
