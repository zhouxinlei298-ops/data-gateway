package org.apollo.data.gateway.application.service.workflow;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceQueryDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowInstanceNodeQueryDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceDetailVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowInstanceVO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowNodeInstanceVO;

import java.util.List;

/**
 * 工作流实例查询服务。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
public interface WorkflowInstanceService {

    Page<WorkflowInstanceVO> page(Page<?> page, WorkflowInstanceQueryDTO queryDTO);

    WorkflowInstanceDetailVO detail(String workflowInstanceId);

    List<WorkflowNodeInstanceVO> nodeList(WorkflowInstanceNodeQueryDTO queryDTO);
}
