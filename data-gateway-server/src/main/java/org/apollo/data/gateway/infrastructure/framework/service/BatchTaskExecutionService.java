package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.thread.ThreadPoolExecutorFactory;
import jakarta.annotation.PreDestroy;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * description: 批量任务执行服务
 * 负责并行调度、超时控制、结果聚合和线程池管理
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Service
public class BatchTaskExecutionService {

    private static final int BATCH_TIMEOUT_SECONDS = 30;

    @Autowired
    private TaskRpcExecutionService taskRpcExecutionService;

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            4, 8, 5, 100, "batch-task-execution-pool", new ThreadPoolExecutor.CallerRunsPolicy());

    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);

    /**
     * 并行执行批量任务实例
     *
     * @param instances 任务实例列表
     * @param clientIp  客户端 IP
     * @param taskLogs  日志集合（线程安全），执行日志会被添加到此处
     * @return 批量执行结果
     */
    public BatchTaskExecutionResult executeBatch(List<TransformTaskInstanceDocument> instances,
                                                  String clientIp,
                                                  List<TransformTaskLogDocument> taskLogs) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = IdUtil.fastSimpleUUID();
            MDC.put("traceId", traceId);
        }

        LocalDateTime batchStartTime = LocalDateTime.now();
        totalRequests.incrementAndGet();

        Map<String, CompletableFuture<TaskExecutionResult>> futureMap = new ConcurrentHashMap<>();

        for (TransformTaskInstanceDocument instance : instances) {
            String targetModelCode = instance.getTargetModelCode();
            CompletableFuture<TaskExecutionResult> future = CompletableFuture.supplyAsync(() -> {
                log.debug("开始执行任务实例: {}-{}-{}", targetModelCode, instance.getTaskId(), instance.getId());
                try {
                    return taskRpcExecutionService.execute(instance, taskLogs, clientIp);
                } catch (Exception e) {
                    log.error("执行任务实例 {} 时发生异常: {}", targetModelCode, e.getMessage());
                    return taskRpcExecutionService.createFailedResult(
                            instance,
                            ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                            e.getMessage()
                    );
                }
            }, executorService);
            futureMap.put(targetModelCode, future);
        }

        return awaitAndAggregate(futureMap, batchStartTime);
    }

    private BatchTaskExecutionResult awaitAndAggregate(
            Map<String, CompletableFuture<TaskExecutionResult>> futureMap,
            LocalDateTime batchStartTime) {

        CompletableFuture<Void> allFutures = CompletableFuture.allOf(
                futureMap.values().toArray(new CompletableFuture[0]));

        CompletableFuture<BatchTaskExecutionResult> batchResultFuture = allFutures.thenApply(v -> {
            Map<String, TaskExecutionResult> results = futureMap.entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().join()));

            long successCount = results.values().stream().filter(TaskExecutionResult::isSuccess).count();
            long failedCount = results.size() - successCount;

            totalSuccess.addAndGet(successCount);
            totalFailed.addAndGet(failedCount);

            return new BatchTaskExecutionResult(
                    UUID.randomUUID().toString(), batchStartTime, results, successCount, failedCount);
        });

        try {
            BatchTaskExecutionResult result = batchResultFuture.get(BATCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long batchDuration = ChronoUnit.MILLIS.between(batchStartTime, LocalDateTime.now());
            totalExecutionTime.addAndGet(batchDuration);
            log.info("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",
                    result.getSuccessCount(), result.getFailedCount(), batchDuration);
            return result;
        } catch (TimeoutException e) {
            return handleTimeout(batchResultFuture, batchStartTime);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return handleInterrupted(batchStartTime);
        } catch (ExecutionException e) {
            return handleExecutionException(e, batchStartTime);
        }
    }

    private BatchTaskExecutionResult handleTimeout(
            CompletableFuture<BatchTaskExecutionResult> batchResultFuture,
            LocalDateTime batchStartTime) {
        log.error("批次任务执行超时（{}秒），取消所有未完成的任务", BATCH_TIMEOUT_SECONDS);
        batchResultFuture.cancel(true);
        Thread.currentThread().interrupt();
        totalFailed.incrementAndGet();

        TaskExecutionResult timeoutResult = new TaskExecutionResult(
                null, null, null, false,
                ExceptionErrorCode.TIME_OUT_ERROR.getErrorCode(), "批次任务执行超时",
                null, 0, batchStartTime, LocalDateTime.now());

        Map<String, TaskExecutionResult> resultMap = new HashMap<>();
        resultMap.put("timeout_error", timeoutResult);
        return new BatchTaskExecutionResult(UUID.randomUUID().toString(), batchStartTime, resultMap, 0, 1);
    }

    private BatchTaskExecutionResult handleInterrupted(LocalDateTime batchStartTime) {
        log.warn("批次任务执行被中断");
        totalFailed.incrementAndGet();

        TaskExecutionResult interruptedResult = new TaskExecutionResult(
                null, null, null, false,
                ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(), "批次任务执行被中断",
                null, 0, batchStartTime, LocalDateTime.now());

        Map<String, TaskExecutionResult> resultMap = new HashMap<>();
        resultMap.put("interrupted_error", interruptedResult);
        return new BatchTaskExecutionResult(UUID.randomUUID().toString(), batchStartTime, resultMap, 0, 1);
    }

    private BatchTaskExecutionResult handleExecutionException(ExecutionException e,
                                                               LocalDateTime batchStartTime) {
        log.error("收集任务结果时发生异常", e);
        totalFailed.incrementAndGet();

        TaskExecutionResult errorResult = new TaskExecutionResult(
                null, null, null, false,
                ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                "收集任务结果时发生异常: " + e.getMessage(),
                null, 0, LocalDateTime.now(), LocalDateTime.now());

        Map<String, TaskExecutionResult> resultMap = new HashMap<>();
        resultMap.put("system_error", errorResult);
        return new BatchTaskExecutionResult(UUID.randomUUID().toString(), LocalDateTime.now(), resultMap, 0, 1);
    }

    @PreDestroy
    public void shutdown() {
        log.info("开始关闭任务执行线程池...");
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                    log.warn("任务执行线程池强制关闭");
                } else {
                    log.info("任务执行线程池已优雅关闭");
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                log.warn("关闭线程池时被中断", e);
            }
        }

        long totalRequestsValue = totalRequests.get();
        if (totalRequestsValue > 0) {
            log.info("过滤器性能统计: 总请求数={}, 成功率={}%, 平均耗时={}ms",
                    totalRequestsValue,
                    (double) totalSuccess.get() / totalRequestsValue * 100,
                    totalExecutionTime.get() / totalRequestsValue);
        }
    }

}
