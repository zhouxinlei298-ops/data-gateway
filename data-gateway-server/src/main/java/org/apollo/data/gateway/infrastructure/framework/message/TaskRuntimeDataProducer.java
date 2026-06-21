package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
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
     * 异步发送任务运行数据，在 boundedElastic 调度器上执行发送操作
     *
     * @param taskInstances   转换任务实例文档列表
     * @param taskLogs        转换任务日志文档列表
     * @param localContextMap 请求上下文信息（租户ID等），不能为 null
     * @return {@link Mono}，发送完成时_complete_，发送失败时_onError_
     */
    public Mono<Void> sendAsync(List<TransformTaskInstanceDocument> taskInstances,
                                List<TransformTaskLogDocument> taskLogs,
                                Map<String, Object> localContextMap) {
        return Mono.fromRunnable(() -> send(taskInstances, taskLogs, localContextMap))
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
        TaskRuntimeDataMessage message = new TaskRuntimeDataMessage()
                .setTaskInstances(taskInstances)
                .setTaskLogs(taskLogs)
                .setLocalContextMap(localContextMap == null ? new HashMap<>() : localContextMap);
        log.info("发送【转换任务数据持久化】保存消息开始，binding={}, taskInstanceCount={}, taskLogCount={}",
                TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT,
                size(taskInstances),
                size(taskLogs));
        try {
            boolean sent = streamBridge.send(TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT, message);
            if (!sent) {
                throw new IllegalStateException("【转换任务数据持久化】保存消息发送失败");
            }
            log.info("发送【转换任务数据持久化】保存消息成功，binding={}, taskInstanceCount={}, taskLogCount={}",
                    TaskRuntimeDataStreamBindings.TASK_RUNTIME_DATA_OUT,
                    size(taskInstances),
                    size(taskLogs));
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
