package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRpcExecutionService.TaskExecutionOutcome;
import org.apollo.gateway.common.enums.TaskStatusEnum;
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
 * 批量任务执行服务
 * <p>
 * 负责并行调度多个转换任务实例的 RPC 执行，提供超时控制和结果聚合能力。
 * 基于 Reactor 响应式实现，使用 {@link Flux#flatMap} 进行并发调度（最大并发数 {@value #MAX_CONCURRENT_REQUESTS}），
 * 整体批次超时为 {@value #BATCH_TIMEOUT_SECONDS} 秒（略大于单请求 30 秒超时，作为兜底保护）。
 * 执行完成后聚合所有成功/失败结果，返回 {@link BatchTaskExecutionResult}。
 * </p>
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
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);
    @Autowired
    private TaskRpcExecutionService taskRpcExecutionService;

    /**
     * 响应式并行执行批量任务实例
     *
     * @param instances 任务实例列表
     * @param clientIp  客户端 IP
     * @return Mono<BatchTaskExecutionResult> 批量执行结果
     */
    public Mono<BatchTaskExecutionResult> executeBatch(List<TransformTaskInstanceDocument> instances,
                                                       String clientIp) {
        validateUniqueTaskIds(instances);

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
                                        .map(outcome -> new TaskInstanceExecutionOutcome(instance, outcome))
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
                                            instance.setStatus(TaskStatusEnum.FAILED.getCode());
                                            TransformTaskLogDocument failedLog = createFailedLog(
                                                    instance,
                                                    clientIp,
                                                    batchStartTime,
                                                    LocalDateTime.now(),
                                                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                                                    e.getMessage());
                                            return Mono.just(new TaskInstanceExecutionOutcome(
                                                    instance,
                                                    new TaskExecutionOutcome(failedResult, failedLog)));
                                        }),
                        MAX_CONCURRENT_REQUESTS
                )
                .collectList()
                .map(outcomes -> aggregateOutcomes(outcomes, batchStartTime))
                .timeout(Duration.ofSeconds(BATCH_TIMEOUT_SECONDS))
                .onErrorResume(TimeoutException.class, e ->
                        Mono.just(handleReactiveTimeout(instances, clientIp, batchStartTime)))
                .doOnNext(result -> {
                    long batchDuration = ChronoUnit.MILLIS.between(batchStartTime, LocalDateTime.now());
                    totalExecutionTime.addAndGet(batchDuration);
                    log.debug("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",
                            result.successCount(), result.failedCount(), batchDuration);
                });
    }

    /**
     * 校验任务实例列表中的 taskId 唯一性
     *
     * @param instances 任务实例列表
     * @throws IllegalArgumentException 如果存在重复的 taskId
     */
    void validateUniqueTaskIds(List<TransformTaskInstanceDocument> instances) {
        Set<String> taskIds = new HashSet<>();
        for (TransformTaskInstanceDocument instance : instances) {
            String taskId = instance.getTaskId();
            if (taskId != null && !taskIds.add(taskId)) {
                throw new IllegalArgumentException("批量任务中存在重复 taskId: " + taskId);
            }
        }
    }

    private BatchTaskExecutionResult aggregateOutcomes(
            List<TaskInstanceExecutionOutcome> outcomes,
            LocalDateTime batchStartTime) {

        Map<String, TaskExecutionResult> results = new LinkedHashMap<>();
        List<TransformTaskLogDocument> allLogs = new ArrayList<>();

        for (TaskInstanceExecutionOutcome executionOutcome : outcomes) {
            TaskExecutionOutcome outcome = executionOutcome.outcome();
            results.put(resolveResultKey(executionOutcome.instance()), outcome.result());
            if (outcome.taskLog() != null) {
                allLogs.add(outcome.taskLog());
            }
        }

        long successCount = results.values().stream()
                .filter(TaskExecutionResult::success).count();
        long failedCount = results.size() - successCount;

        totalSuccess.addAndGet(successCount);
        totalFailed.addAndGet(failedCount);

        return new BatchTaskExecutionResult(
                UUID.randomUUID().toString(), batchStartTime, results,
                successCount, failedCount, allLogs);
    }

    private BatchTaskExecutionResult handleReactiveTimeout(
            List<TransformTaskInstanceDocument> instances,
            String clientIp,
            LocalDateTime batchStartTime) {
        log.error("批次任务执行超时（{}秒），取消所有未完成的任务", BATCH_TIMEOUT_SECONDS);

        Map<String, TaskExecutionResult> resultMap = new LinkedHashMap<>();
        List<TransformTaskLogDocument> taskLogs = new ArrayList<>();
        LocalDateTime timeoutTime = LocalDateTime.now();
        long duration = ChronoUnit.MILLIS.between(batchStartTime, timeoutTime);

        for (TransformTaskInstanceDocument instance : instances) {
            instance.setStatus(TaskStatusEnum.FAILED.getCode());
            TaskExecutionResult timeoutResult = new TaskExecutionResult(
                    instance.getTaskId(),
                    instance.getTargetModelCode(),
                    instance.getTargetModelName(),
                    false,
                    ExceptionErrorCode.TIME_OUT_ERROR.getErrorCode(),
                    "批次任务执行超时",
                    null,
                    duration,
                    batchStartTime,
                    timeoutTime);
            resultMap.put(resolveResultKey(instance), timeoutResult);
            taskLogs.add(createFailedLog(
                    instance,
                    clientIp,
                    batchStartTime,
                    timeoutTime,
                    ExceptionErrorCode.TIME_OUT_ERROR.getErrorCode(),
                    "批次任务执行超时"));
        }

        totalFailed.addAndGet(instances.size());

        return new BatchTaskExecutionResult(
                UUID.randomUUID().toString(), batchStartTime, resultMap, 0, instances.size(), taskLogs);
    }

    private TransformTaskLogDocument createFailedLog(
            TransformTaskInstanceDocument instance,
            String clientIp,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String errorCode,
            String errorMessage) {
        long duration = ChronoUnit.MILLIS.between(startTime, endTime);
        return new TransformTaskLogDocument()
                .setTenantId(instance.getTenantId())
                .setIpAddress(clientIp)
                .setRequestId(IdUtil.getSnowflakeNextId())
                .setTaskId(instance.getTaskId())
                .setInstanceId(instance.getId())
                .setModelCode(instance.getTargetModelCode())
                .setModelName(instance.getTargetModelName())
                .setRequestUrl(instance.getRequestUrl())
                .setRequestMethod(instance.getRequestMethod())
                .setRequestHeaders(instance.getRequestHeaders())
                .setRequestBody(instance.getTargetData())
                .setRequestTime(startTime)
                .setResponseTime(endTime)
                .setDuration(duration)
                .setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR)
                .setErrorCode(errorCode)
                .setErrorMessage(errorMessage);
    }

    private String resolveResultKey(TransformTaskInstanceDocument instance) {
        if (instance.getTaskId() != null) {
            return instance.getTaskId();
        }
        if (instance.getId() != null) {
            return String.valueOf(instance.getId());
        }
        return instance.getTargetModelCode();
    }

    private record TaskInstanceExecutionOutcome(
            TransformTaskInstanceDocument instance,
            TaskExecutionOutcome outcome) {
    }

}
