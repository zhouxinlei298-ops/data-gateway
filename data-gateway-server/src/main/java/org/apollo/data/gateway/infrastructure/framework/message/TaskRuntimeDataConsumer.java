package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataConsumer implements Consumer<TaskRuntimeDataMessage> {

    private final TaskRuntimeStoreService taskRuntimeStoreService;

    @Override
    public void accept(TaskRuntimeDataMessage message) {
        consume(message);
    }

    public void consume(TaskRuntimeDataMessage message) {
        log.info("处理【转换任务数据持久化】保存消息开始，binding=taskRuntimeDataConsumer-in-0, taskInstanceCount={}, taskLogCount={}",
                size(message.getTaskInstances()),
                size(message.getTaskLogs()));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            taskRuntimeStoreService.saveRuntimeData(
                    message.getTaskInstances(),
                    message.getTaskLogs());
            log.info("处理【转换任务数据持久化】保存消息成功，binding=taskRuntimeDataConsumer-in-0, taskInstanceCount={}, taskLogCount={}",
                    size(message.getTaskInstances()),
                    size(message.getTaskLogs()));
        } catch (Exception e) {
            log.error("处理【转换任务数据持久化】保存消息失败，达到最大重试次数后将进入死信队列，binding=taskRuntimeDataConsumer-in-0, taskInstanceCount={}, taskLogCount={}",
                    size(message.getTaskInstances()),
                    size(message.getTaskLogs()),
                    e);
            throw new IllegalStateException("【转换任务数据持久化】保存失败", e);
        } finally {
            RequestLocalContextHolder.remove();
        }
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }
}
