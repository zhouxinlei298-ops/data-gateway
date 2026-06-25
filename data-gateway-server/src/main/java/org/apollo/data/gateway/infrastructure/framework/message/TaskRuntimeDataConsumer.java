package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeStoreService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * 转换任务运行数据消息消费者
 * <p>
 * 消费 RabbitMQ 中由 {@link TaskRuntimeDataProducer} 投递的任务运行数据消息，
 * 调用 {@link TaskRuntimeStoreService} 将任务实例和日志持久化到 MongoDB。
 * 消费失败时会抛出异常触发消息重试，达到最大重试次数后进入死信队列。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRuntimeDataConsumer implements Consumer<TaskRuntimeDataMessage> {

    /**
     * 任务运行数据持久化服务
     */
    private final TaskRuntimeStoreService taskRuntimeStoreService;
    private final WorkflowRuntimeProgressService workflowRuntimeProgressService;
    private final WorkflowRuntimeStoreService workflowRuntimeStoreService;

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    /**
     * Spring Cloud Stream 函数式消费者入口
     *
     * @param message 任务运行数据消息
     */
    @Override
    public void accept(TaskRuntimeDataMessage message) {
        consume(message);
    }

    /**
     * 消费任务运行数据消息，恢复上下文后持久化到 MongoDB
     *
     * @param message 包含任务实例列表、任务日志列表和请求上下文的消​​息对象
     */
    public void consume(TaskRuntimeDataMessage message) {
        log.info("处理【转换任务数据持久化】保存消息开始，binding=taskRuntimeDataConsumer-in-0, taskInstanceCount={}, taskLogCount={}",
                size(message.getTaskInstances()),
                size(message.getTaskLogs()));
        RequestLocalContextHolder.setLocalMap(message.getLocalContextMap());
        try {
            taskRuntimeStoreService.saveRuntimeData(
                    message.getTaskInstances(),
                    message.getTaskLogs());
            // 工作流运行态：upsert 实例/节点实例/节点记录，必须在 progressByTaskInstances 之前执行，
            // 确保 nodeRecord 按 taskInstanceId 存在，状态推进才能正确找到记录。
            WorkflowRuntimeContext runtimeContext = message.getRuntimeContext();
            if (runtimeContext != null) {
                workflowRuntimeStoreService.persistRuntime(
                        runtimeContext,
                        message.getCurrentNodeInstance());
            }
            workflowRuntimeProgressService.progressByTaskInstances(message.getTaskInstances(), message.getTaskLogs());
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
}
