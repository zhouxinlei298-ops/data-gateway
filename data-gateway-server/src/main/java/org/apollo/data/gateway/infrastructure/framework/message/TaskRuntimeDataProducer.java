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

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataProducer {

    private final StreamBridge streamBridge;

    public void send(List<TransformTaskInstanceDocument> taskInstances,
                     List<TransformTaskLogDocument> taskLogs) {
        send(taskInstances, taskLogs, RequestLocalContextHolder.getLocalMap());
    }

    public Mono<Void> sendAsync(List<TransformTaskInstanceDocument> taskInstances,
                                List<TransformTaskLogDocument> taskLogs,
                                Map<String, Object> localContextMap) {
        return Mono.fromRunnable(() -> send(taskInstances, taskLogs, localContextMap))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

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

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
