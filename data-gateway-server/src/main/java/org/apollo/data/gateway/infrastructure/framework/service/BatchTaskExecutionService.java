package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRpcExecutionService.TaskExecutionOutcome;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * description: 批量任务执行服务
 * 负责并行调度、超时控制、结果聚合（响应式实现）
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Service
public class BatchTaskExecutionService {

    /**
     * 批量超时需略大于单请求超时（WebClient responseTimeout=30s），
     * 让单请求超时先触发，batch timeout 作为兜底保护
     */
    private static final int BATCH_TIMEOUT_SECONDS = 35;
    private static final int MAX_CONCURRENT_REQUESTS = 8;

    @Autowired
    private TaskRpcExecutionService taskRpcExecutionService;

    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);

    /**
     * 响应式并行执行批量任务实例
     *
     * @param instances 任务实例列表
     * @param clientIp  客户端 IP
     * @return Mono<BatchTaskExecutionResult> 批量执行结果
     */
    public Mono<BatchTaskExecutionResult> executeBatch(List<TransformTaskInstanceDocument> instances,
                                                        String clientIp) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = IdUtil.fastSimpleUUID();
            MDC.put("traceId", traceId);
        }

        LocalDateTime batchStartTime = LocalDateTime.now();
        totalRequests.incrementAndGet();

        return Flux.fromIterable(instances)
                .flatMap(instance ->
                        taskRpcExecutionService.execute(instance, clientIp)
                                .doOnSubscribe(s -> log.debug("开始执行任务实例: {}-{}-{}",
                                        instance.getTargetModelCode(),
                                        instance.getTaskId(),
                                        instance.getId()))
                                .onErrorResume(Exception.class, e -> {
                                    log.error("执行任务实例 {} 时发生异常: {}",
                                            instance.getTargetModelCode(), e.getMessage());
                                    TaskExecutionResult failedResult =
                                            taskRpcExecutionService.createFailedResult(
                                                    instance,
                                                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                                                    e.getMessage()
                                            );
                                    return Mono.just(new TaskExecutionOutcome(failedResult, new TransformTaskLogDocument()));
                                }),
                        MAX_CONCURRENT_REQUESTS
                )
                .collectList()
                .map(outcomes -> aggregateOutcomes(outcomes, instances, batchStartTime))
                .timeout(Duration.ofSeconds(BATCH_TIMEOUT_SECONDS))
                .onErrorResume(TimeoutException.class, e ->
                        Mono.just(handleReactiveTimeout(batchStartTime)))
                .doOnNext(result -> {
                    long batchDuration = ChronoUnit.MILLIS.between(batchStartTime, LocalDateTime.now());
                    totalExecutionTime.addAndGet(batchDuration);
                    log.info("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",
                            result.getSuccessCount(), result.getFailedCount(), batchDuration);
                });
    }

    private BatchTaskExecutionResult aggregateOutcomes(
            List<TaskExecutionOutcome> outcomes,
            List<TransformTaskInstanceDocument> instances,
            LocalDateTime batchStartTime) {

        Map<String, TaskExecutionResult> results = new LinkedHashMap<>();
        List<TransformTaskLogDocument> allLogs = new ArrayList<>();

        for (int i = 0; i < outcomes.size(); i++) {
            TaskExecutionOutcome outcome = outcomes.get(i);
            String targetModelCode = instances.get(i).getTargetModelCode();
            results.put(targetModelCode, outcome.result());
            allLogs.add(outcome.taskLog());
        }

        long successCount = results.values().stream()
                .filter(TaskExecutionResult::isSuccess).count();
        long failedCount = results.size() - successCount;

        totalSuccess.addAndGet(successCount);
        totalFailed.addAndGet(failedCount);

        return new BatchTaskExecutionResult(
                UUID.randomUUID().toString(), batchStartTime, results,
                successCount, failedCount, allLogs);
    }

    private BatchTaskExecutionResult handleReactiveTimeout(LocalDateTime batchStartTime) {
        log.error("批次任务执行超时（{}秒），取消所有未完成的任务", BATCH_TIMEOUT_SECONDS);
        totalFailed.incrementAndGet();

        TaskExecutionResult timeoutResult = new TaskExecutionResult(
                null, null, null, false,
                ExceptionErrorCode.TIME_OUT_ERROR.getErrorCode(), "批次任务执行超时",
                null, 0, batchStartTime, LocalDateTime.now());

        Map<String, TaskExecutionResult> resultMap = new HashMap<>();
        resultMap.put("timeout_error", timeoutResult);
        return new BatchTaskExecutionResult(
                UUID.randomUUID().toString(), batchStartTime, resultMap, 0, 1, Collections.emptyList());
    }

}
