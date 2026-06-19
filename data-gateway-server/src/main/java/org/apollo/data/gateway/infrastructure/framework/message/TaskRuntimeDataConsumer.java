package org.apollo.data.gateway.infrastructure.framework.message;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRuntimeStoreService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowReadyNodeExecutor;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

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

    /** 任务运行数据持久化服务 */
    private final TaskRuntimeStoreService taskRuntimeStoreService;
    private final WorkflowRuntimeProgressService workflowRuntimeProgressService;
    private final WorkflowReadyNodeExecutor workflowReadyNodeExecutor;
    private final MongoTemplate mongoTemplate;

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
            Set<String> workflowInstanceIds = resolveWorkflowInstanceIds(message.getTaskInstances());
            workflowRuntimeProgressService.progressByTaskInstances(message.getTaskInstances());
            workflowInstanceIds.forEach(workflowReadyNodeExecutor::drainReadyNodes);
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

    private Set<String> resolveWorkflowInstanceIds(List<TransformTaskInstanceDocument> taskInstances) {
        if (taskInstances == null || taskInstances.isEmpty()) {
            return Set.of();
        }
        List<Long> taskInstanceIds = taskInstances.stream()
                .map(TransformTaskInstanceDocument::getId)
                .filter(Objects::nonNull)
                .toList();
        if (taskInstanceIds.isEmpty()) {
            return Set.of();
        }
        List<WorkflowNodeInstanceDocument> nodeInstances = mongoTemplate.find(
                        new Query(Criteria.where("transformTaskInstanceId").in(taskInstanceIds)),
                        WorkflowNodeInstanceDocument.class);
        if (nodeInstances == null || nodeInstances.isEmpty()) {
            return Set.of();
        }
        return nodeInstances
                .stream()
                .map(WorkflowNodeInstanceDocument::getWorkflowInstanceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
