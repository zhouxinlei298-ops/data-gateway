package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 转换任务运行数据消息生产者
 * <p>
 * 负责将任务实例和任务日志数据通过 Spring Cloud Stream（RabbitMQ）异步投递，
 * 避免主请求链路同步等待 MongoDB 写入，提升 /openapi/** 热点链路的响应性能。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataProducer {

    /**
     * Spring Cloud Stream 桥接器，用于向 binding 发送消息
     */
    private final StreamBridge streamBridge;

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /**
     * 同步发送任务运行数据，自动从 {@link RequestLocalContextHolder} 获取当前线程上下文
     *
     * @param taskInstances 转换任务实例文档列表
     * @param taskLogs      转换任务日志文档列表
     */
    public void send(List<TransformTaskInstanceDocument> taskInstances,
                     List<TransformTaskLogDocument> taskLogs) {
        send(taskInstances, taskLogs, RequestLocalContextHolder.getLocalMap());
    }

    /**
     * 异步发送任务运行数据（含工作流运行态），在 boundedElastic 调度器上执行发送操作。
     * <p>合并后一条消息同时承载任务持久化数据和工作流运行态，消费端按 {@code runtimeContext}
     * 是否为空决定是否执行工作流持久化与状态推进。</p>
     *
     * @param taskInstances      转换任务实例文档列表
     * @param taskLogs           转换任务日志文档列表
     * @param localContextMap    请求上下文信息
     * @param runtimeContext     工作流运行期上下文；非工作流请求传 null
     * @param currentNodeInstance 工作流当前节点实例；非工作流请求传 null
     * @return {@link Mono}，发送完成时 _complete_，发送失败时 _onError_
     */
    public Mono<Void> sendAsync(List<TransformTaskInstanceDocument> taskInstances,
                                List<TransformTaskLogDocument> taskLogs,
                                Map<String, Object> localContextMap,
                                WorkflowRuntimeContext runtimeContext,
                                WorkflowNodeInstanceDocument currentNodeInstance) {
        return Mono.fromRunnable(() -> send(taskInstances, taskLogs, localContextMap, runtimeContext, currentNodeInstance))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    /**
     * 同步发送任务运行数据，携带指定的上下文信息
     *
     * @param taskInstances   转换任务实例文档列表
     * @param taskLogs        转换任务日志文档列表
     * @param localContextMap 请求上下文信息（租户ID等），为 null 时使用空 Map
     */
    public void send(List<TransformTaskInstanceDocument> taskInstances,
                     List<TransformTaskLogDocument> taskLogs,
                     Map<String, Object> localContextMap) {
        send(taskInstances, taskLogs, localContextMap, null, null);
    }

    /**
     * 同步发送任务运行数据（含工作流运行态），携带指定的上下文与工作流信息。
     *
     * @param taskInstances      转换任务实例文档列表
     * @param taskLogs           转换任务日志文档列表
     * @param localContextMap    请求上下文信息，为 null 时使用空 Map
     * @param runtimeContext     工作流运行期上下文，非工作流请求传 null
     * @param currentNodeInstance 工作流当前节点实例，非工作流请求传 null
     */
    public void send(List<TransformTaskInstanceDocument> taskInstances,
                     List<TransformTaskLogDocument> taskLogs,
                     Map<String, Object> localContextMap,
                     WorkflowRuntimeContext runtimeContext,
                     WorkflowNodeInstanceDocument currentNodeInstance) {
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(localContextMap == null ? new HashMap<>() : localContextMap)
                .setRuntimeContext(runtimeContext)
                .setCurrentNodeInstance(currentNodeInstance);
        boolean hasWorkflow = runtimeContext != null;
        String nodeKey = null;
        Long currentTaskInstanceId = null;
        if (ObjectUtils.isNotEmpty(currentNodeInstance)){
            nodeKey = currentNodeInstance.getNodeKey();
            currentTaskInstanceId = currentNodeInstance.getCurrentTaskInstanceId();
        }
        String workflowInstanceId = runtimeContext == null ? null : runtimeContext.getWorkflowInstanceId();
        log.info("发送【转换任务数据持久化】保存消息开始，binding={}, taskInstanceCount={}, taskLogCount={}, hasWorkflow={}, workflowInstanceId={}, nodeKey={}, taskInstanceId={}",
                TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT,
                size(taskInstances),
                size(taskLogs),
                hasWorkflow,
                workflowInstanceId,
                nodeKey,
                currentTaskInstanceId);
        try {
            boolean sent = streamBridge.send(TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT, message);
            if (!sent) {
                throw new IllegalStateException("【转换任务数据持久化】保存消息发送失败");
            }
            log.info("发送【转换任务数据持久化】保存消息成功，binding={}, taskInstanceCount={}, taskLogCount={}, hasWorkflow={}, workflowInstanceId={}",
                    TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT,
                    size(taskInstances),
                    size(taskLogs),
                    hasWorkflow,
                    runtimeContext == null ? null : runtimeContext.getWorkflowInstanceId());
        } catch (Exception e) {
            log.error("发送【转换任务数据持久化】保存消息失败，binding={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT,
                    size(taskInstances),
                    size(taskLogs),
                    e);
            throw e;
        }
    }
}
