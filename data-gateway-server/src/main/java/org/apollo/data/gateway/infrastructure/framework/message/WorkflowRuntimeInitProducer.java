package org.apollo.data.gateway.infrastructure.framework.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.Map;

/**
 * 工作流运行态初始化消息生产者。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowRuntimeInitProducer {

    private final StreamBridge streamBridge;

    public Mono<Void> sendAsync(WorkflowRuntimeInitMessage message) {
        return Mono.fromRunnable(() -> send(message))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    public void send(WorkflowRuntimeInitMessage message) {
        if (message.getLocalContextMap() == null) {
            message.setLocalContextMap(new HashMap<>());
        }
        log.info("发送【工作流运行态初始化】消息开始，binding={}, workflowInstanceId={}",
                TaskRuntimeDataStreamBindings.WORKFLOW_RUNTIME_INIT_OUT,
                message.getRuntimeContext() == null ? null : message.getRuntimeContext().getWorkflowInstanceId());
        boolean sent = streamBridge.send(TaskRuntimeDataStreamBindings.WORKFLOW_RUNTIME_INIT_OUT, message);
        if (!sent) {
            throw new IllegalStateException("【工作流运行态初始化】消息发送失败");
        }
        log.info("发送【工作流运行态初始化】消息成功，binding={}, workflowInstanceId={}",
                TaskRuntimeDataStreamBindings.WORKFLOW_RUNTIME_INIT_OUT,
                message.getRuntimeContext() == null ? null : message.getRuntimeContext().getWorkflowInstanceId());
    }
}
