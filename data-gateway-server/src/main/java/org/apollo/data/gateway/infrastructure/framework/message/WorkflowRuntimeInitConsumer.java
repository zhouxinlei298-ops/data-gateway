package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowReadyNodeExecutor;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeStoreService;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

/**
 * 工作流运行态初始化消息消费者。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowRuntimeInitConsumer implements Consumer<WorkflowRuntimeInitMessage> {

    private final WorkflowRuntimeStoreService workflowRuntimeStoreService;
    private final WorkflowRuntimeProgressService workflowRuntimeProgressService;
    private final WorkflowReadyNodeExecutor workflowReadyNodeExecutor;

    @Override
    public void accept(WorkflowRuntimeInitMessage message) {
        log.info("处理【工作流运行态初始化】消息开始，workflowInstanceId={}",
                message.getRuntimeContext() == null ? null : message.getRuntimeContext().getWorkflowInstanceId());
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            workflowRuntimeStoreService.initializeRuntime(message);
            if (message.getRuntimeContext() != null) {
                workflowRuntimeProgressService.progressWorkflowInstance(message.getRuntimeContext().getWorkflowInstanceId());
                workflowReadyNodeExecutor.drainReadyNodes(message.getRuntimeContext().getWorkflowInstanceId());
            }
            log.info("处理【工作流运行态初始化】消息成功，workflowInstanceId={}",
                    message.getRuntimeContext() == null ? null : message.getRuntimeContext().getWorkflowInstanceId());
        } catch (Exception e) {
            log.error("处理【工作流运行态初始化】消息失败，达到最大重试次数后将进入死信队列，workflowInstanceId={}",
                    message.getRuntimeContext() == null ? null : message.getRuntimeContext().getWorkflowInstanceId(), e);
            throw new IllegalStateException("【工作流运行态初始化】失败", e);
        } finally {
            RequestLocalContextHolder.remove();
        }
    }
}
