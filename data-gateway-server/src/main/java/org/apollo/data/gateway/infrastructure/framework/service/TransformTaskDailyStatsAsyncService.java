package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.core.thread.ThreadPoolExecutorFactory;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskDailyStats;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskDailyStatsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 异步写入每日统计服务
 * 在批量 RPC 执行完成后，异步将统计数据原子递增到 sys_transform_task_daily_stats 表
 *
 * @author zhouxinlei
 */
@Slf4j
@Component
public class TransformTaskDailyStatsAsyncService {

    @Autowired
    private TransformTaskDailyStatsMapper statsMapper;

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            2, 4, 5, 50, "daily-stats-pool", new ThreadPoolExecutor.AbortPolicy());

    /**
     * 异步记录每日统计
     *
     * @param tenantId     租户ID（提前从调用线程提取，避免异步线程 ThreadLocal 丢失）
     * @param taskRequests TaskRequest 列表（含 TransformTask 引用，提供元数据）
     * @param batchResult  批量执行结果（含成功/失败/耗时）
     */
    public void recordStatsAsync(String tenantId,
                                 List<TaskRequest> taskRequests,
                                 BatchTaskExecutionResult batchResult) {
        if (batchResult == null || batchResult.getResults() == null
                || batchResult.getResults().isEmpty()) {
            return;
        }

        Map<String, TransformTask> taskMap = taskRequests.stream()
                .map(TaskRequest::getTransformTask)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        TransformTask::getTaskId,
                        Function.identity(),
                        (existing, replacement) -> existing));

        Map<String, TaskExecutionResult> results = batchResult.getResults();

        try {
            CompletableFuture.runAsync(() -> {
                try {
                    for (TaskExecutionResult result : results.values()) {
                        TransformTask task = taskMap.get(result.getTaskId());
                        if (task == null) {
                            log.warn("统计写入跳过：未找到 taskId={} 对应的 TransformTask", result.getTaskId());
                            continue;
                        }
                        doUpsertStats(tenantId, task, result);
                    }
                } catch (Exception e) {
                    log.error("异步写入每日统计失败", e);
                }
            }, executorService).exceptionally(ex -> {
                log.error("每日统计异步任务异常", ex);
                return null;
            });
        } catch (RejectedExecutionException e) {
            log.warn("每日统计异步任务提交被拒绝，跳过本次统计写入，tenantId={}, resultCount={}",
                    tenantId, results.size(), e);
        }
    }

    private void doUpsertStats(String tenantId, TransformTask task, TaskExecutionResult result) {
        TransformTaskDailyStats stats = new TransformTaskDailyStats();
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

        statsMapper.upsertDailyStats(stats);
    }

    @PreDestroy
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(15, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
