package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.constant.BaseContextConstants;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.message.TransformTaskDailyStatsProducer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 异步写入每日统计服务
 * <p>
 * 在批量 RPC 执行完成后，将统计数据（成功次数、失败次数、耗时等）通过
 * {@link TransformTaskDailyStatsProducer} 异步投递到消息队列，
 * 最终由消费者原子递增写入 sys_transform_task_daily_stats 表。
 * 统计消息发送失败不影响主响应返回。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-10
 */
@Slf4j
@Component
public class TransformTaskDailyStatsAsyncService {

    @Autowired
    private TransformTaskDailyStatsProducer dailyStatsProducer;

    /**
     * 异步记录每日统计
     *
     * @param tenantId     租户ID（提前从调用线程提取，避免异步线程 ThreadLocal 丢失）
     * @param taskRpcInvocationList TaskRpcInvocation 列表（含 TransformTask 引用，提供元数据）
     * @param batchResult  批量执行结果（含成功/失败/耗时）
     */
    public void recordStatsAsync(String tenantId,
                                 List<TaskRpcInvocation> taskRpcInvocationList,
                                 BatchTaskExecutionResult batchResult) {
        if (batchResult == null || batchResult.getResults() == null
                || batchResult.getResults().isEmpty()) {
            return;
        }

        Map<String, TransformTask> taskMap = taskRpcInvocationList.stream()
                .map(TaskRpcInvocation::getTransformTask)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        TransformTask::getTaskId,
                        Function.identity(),
                        (existing, replacement) -> existing));

        List<TransformTaskDailyStats> statsList = batchResult.getResults().values().stream()
                .map(result -> buildStats(tenantId, taskMap.get(result.getTaskId()), result))
                .filter(Objects::nonNull)
                .toList();
        if (statsList.isEmpty()) {
            return;
        }

        dailyStatsProducer.sendAsync(statsList, buildLocalContextMap(tenantId))
                .subscribe(
                        unused -> {
                        },
                        e -> log.error("任务每日统计消息发送失败，不影响响应返回，tenantId={}, statsCount={}",
                                tenantId, statsList.size(), e));
    }

    private TransformTaskDailyStats buildStats(String tenantId, TransformTask task, TaskExecutionResult result) {
        if (task == null) {
            log.warn("统计写入跳过：未找到 taskId={} 对应的 TransformTask", result.getTaskId());
            return null;
        }
        TransformTaskDailyStats stats = new TransformTaskDailyStats();
        stats.setId(IdUtil.getSnowflakeNextId());
        stats.setTenantId(tenantId);
        stats.setTaskId(task.getTaskId());
        stats.setTaskName(task.getTaskName());
        stats.setSourceAppId(task.getSourceAppId());
        stats.setTargetAppId(task.getTargetAppId());
        stats.setTargetModelCode(task.getTargetModelCode());
        stats.setTargetModelName(task.getTargetModelName());
        stats.setStatDate(LocalDate.now());
        stats.setTotalCount(1);
        stats.setSuccessCount(result.isSuccess() ? 1 : 0);
        stats.setFailedCount(result.isSuccess() ? 0 : 1);
        stats.setTotalDuration(result.getDuration());
        return stats;
    }

    private Map<String, Object> buildLocalContextMap(String tenantId) {
        Map<String, Object> localContextMap = new HashMap<>();
        localContextMap.put(BaseContextConstants.TENANT_ID, tenantId);
        return localContextMap;
    }
}
