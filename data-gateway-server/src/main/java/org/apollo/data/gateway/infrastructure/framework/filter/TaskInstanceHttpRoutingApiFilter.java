package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.alibaba.ttl.threadpool.TtlExecutors;
import com.github.lianjiatech.retrofit.spring.boot.exception.RetrofitException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例转发请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TaskInstanceHttpRoutingApiFilter implements ApiFilter, Ordered {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;
    @Autowired
    private TransformTaskLogRepository transformTaskLogRepository;
    @Autowired
    private AlarmSendNoticeService alarmSendNoticeService;
    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;
    @Autowired
    private RetryRegistry retryRegistry;
    @Autowired
    private MeterRegistry meterRegistry;

    private final ExecutorService taskExecutor = TtlExecutors.getTtlExecutorService(new ThreadPoolExecutor(2,
            4,
            10,
            TimeUnit.MILLISECONDS,
            new LinkedBlockingQueue<>(500),
            new BasicThreadFactory.Builder().namingPattern("task-instance-send-forward").build(),
            new ThreadPoolExecutor.CallerRunsPolicy())
    );

    // 性能监控指标
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);

    public TaskInstanceHttpRoutingApiFilter() {
    }

    @Override
    @Timed(value = "task.filter.execution", description = "Time taken to execute the task filter")
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = IdUtil.fastSimpleUUID();
            MDC.put("traceId", traceId);
        }

        List<TransformTaskInstance> taskInstances = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        ArgumentAssert.notEmpty(taskInstances, "任务实例不能为空");

        LocalDateTime batchStartTime = LocalDateTime.now();
        totalRequests.incrementAndGet();
        List<TransformTaskLog> taskLogs = new ArrayList<>();
        Map<String, CompletableFuture<TaskExecutionResult>> futureMap = new ConcurrentHashMap<>();
        // 并行执行多个任务实例
        for (TransformTaskInstance instance : taskInstances) {
            String modelCode = instance.getTargetModelCode();
            String circuitBreakerId = instance.getTargetModelCode()
                    .concat("-").concat(instance.getTaskId())
                    .concat("-").concat(String.valueOf(instance.getId()));

            // 获取或创建断路器
            CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(circuitBreakerId);
            // 获取或创建重试器
            Retry retry = retryRegistry.retry(circuitBreakerId);
            // 使用 CompletableFuture 执行任务，结合 CircuitBreaker 和 Retry
            CompletableFuture<TaskExecutionResult> future = CompletableFuture.supplyAsync(() -> {
                log.debug("开始执行任务实例: {}", circuitBreakerId);
                // 使用 CircuitBreaker 和 Retry 包装任务执行
                Supplier<TaskExecutionResult> decoratedSupplier = Retry.decorateSupplier(retry,
                        CircuitBreaker.decorateSupplier(circuitBreaker, () -> executeTaskInstanceWithRetry(instance, taskLogs, retry))
                );

                try {
                    return decoratedSupplier.get();
                } catch (Exception e) {
                    log.error("执行任务实例 {} 时发生异常: {}", modelCode, e.getMessage());

                    // 记录熔断事件
                    if (e instanceof CallNotPermittedException) {
                        log.warn("系统 {} 处于熔断状态，拒绝请求", modelCode);
                        meterRegistry.counter("circuit.breaker.open", "model", modelCode).increment();
                    }

                    // 创建失败结果
                    return createFailedResult(
                            instance,
                            ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                            "执行任务时发生异常: " + e.getMessage()
                    );
                }
            }, taskExecutor);
            futureMap.put(modelCode, future);
        }

        // 等待所有任务完成并收集结果
        CompletableFuture<Void> allFutures = CompletableFuture.allOf(
                futureMap.values().toArray(new CompletableFuture[0])
        );

        CompletableFuture<BatchTaskExecutionResult> batchResultFuture = allFutures.thenApply(v -> {
            Map<String, TaskExecutionResult> results = futureMap.entrySet().stream()
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            entry -> entry.getValue().join()
                    ));

            // 计算总体统计信息
            long successCount = results.values().stream()
                    .filter(TaskExecutionResult::isSuccess)
                    .count();

            long failedCount = results.size() - successCount;

            // 更新总体统计指标
            totalSuccess.addAndGet(successCount);
            totalFailed.addAndGet(failedCount);

            return new BatchTaskExecutionResult(
                    UUID.randomUUID().toString(),
                    batchStartTime,
                    results,
                    successCount,
                    failedCount
            );
        });

        BatchTaskExecutionResult batchResult;
        try {
            batchResult = batchResultFuture.get();
            long batchDuration = ChronoUnit.MILLIS.between(batchStartTime, LocalDateTime.now());
            totalExecutionTime.addAndGet(batchDuration);

            log.info("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",
                    batchResult.getSuccessCount(),
                    batchResult.getFailedCount(),
                    batchDuration
            );

            meterRegistry.timer("batch.task.execution").record(batchDuration, TimeUnit.MILLISECONDS);
        } catch (InterruptedException | ExecutionException e) {
            Thread.currentThread().interrupt();
            log.error("收集任务结果时发生异常", e);

            // 创建一个包含单个失败结果的批次结果
            Map<String, TaskExecutionResult> errorResultMap = new HashMap<>();
            TaskExecutionResult errorResult = new TaskExecutionResult(
                    null,
                    null,
                    null,
                    false,
                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                    "收集任务结果时发生异常: " + e.getMessage(),
                    null,
                    0,
                    LocalDateTime.now(),
                    LocalDateTime.now()
            );
            errorResultMap.put("system_error", errorResult);

            batchResult = new BatchTaskExecutionResult(
                    UUID.randomUUID().toString(),
                    LocalDateTime.now(),
                    errorResultMap,
                    0,
                    1
            );
            totalFailed.incrementAndGet();
            meterRegistry.counter("batch.task.failure").increment();
        }

        // 批量更新任务状态和保存日志
        saveTaskStatusAndLogs(taskInstances, taskLogs);

        // 返回统一封装的结果
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR, batchResult);
        return chain.filter(exchange);
    }

    private TaskExecutionResult executeTaskInstanceWithRetry(TransformTaskInstance instance,
                                                             List<TransformTaskLog> taskLogs,
                                                             Retry retry) {
        LocalDateTime startTime = LocalDateTime.now();
        TransformTaskLog transformTaskLog = new TransformTaskLog();
        transformTaskLog.setRequestId(IdUtil.getSnowflakeNextId());
        transformTaskLog.setTaskId(instance.getId());
        transformTaskLog.setInstanceId(instance.getId());
        transformTaskLog.setModelCode(instance.getTargetModelCode());
        transformTaskLog.setModelName(instance.getTargetModelName());
        transformTaskLog.setRequestUrl(instance.getRequestUrl());
        transformTaskLog.setRequestMethod(instance.getRequestMethod());
        transformTaskLog.setRequestTime(startTime);

        // 使用重试器执行任务
        Supplier<TaskExecutionResult> retryableSupplier = Retry
                .decorateSupplier(retry, () -> executeTaskInstance(instance, transformTaskLog));

        try {
            TaskExecutionResult result = retryableSupplier.get();
            taskLogs.add(transformTaskLog);

            if (result.isSuccess()) {
                log.debug("任务实例 {} 执行成功，耗时 {}ms", instance.getTargetModelCode(), result.getDuration());
                // 成功状态
                updateTaskStatus(instance, 3);
                meterRegistry.counter("task.execution.success", "model", instance.getTargetModelCode()).increment();
            } else {
                log.warn("任务实例 {} 执行失败，错误码: {}, 错误信息: {}",
                        instance.getTargetModelCode(),
                        result.getErrorCode(),
                        result.getErrorMessage()
                );
                // 失败状态
                updateTaskStatus(instance, 2);
                meterRegistry.counter("task.execution.failure", "model", instance.getTargetModelCode()).increment();
            }

            return result;
        } catch (Exception e) {
            log.error("执行任务实例 {} 时发生异常", instance.getTargetModelCode(), e);
            long duration = ChronoUnit.MILLIS.between(startTime, LocalDateTime.now());

            TaskExecutionResult result = new TaskExecutionResult(
                    instance.getTaskId(),
                    instance.getTargetModelCode(),
                    instance.getTargetModelName(),
                    false,
                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                    "执行任务时发生异常: " + e.getMessage(),
                    null,
                    duration,
                    startTime,
                    LocalDateTime.now()
            );

            transformTaskLog.setErrorCode(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode());
            transformTaskLog.setErrorMessage(e.getMessage());
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            transformTaskLog.setResponseTime(LocalDateTime.now());
            transformTaskLog.setDuration(duration);
            taskLogs.add(transformTaskLog);
            // 失败状态
            updateTaskStatus(instance, 2);
            meterRegistry.counter("task.execution.exception", "model", instance.getTargetModelCode()).increment();
            return result;
        }
    }

    private TaskExecutionResult executeTaskInstance(TransformTaskInstance instance, TransformTaskLog transformTaskLog) {
        RpcTypeEnum rpcType = RpcTypeEnum.get(instance.getRpcType());
        ArgumentAssert.notNull(rpcType, "未知RPC类型");

        RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
        HttpCommandType commandType = HttpCommandType.get(instance.getRequestMethod());
        HttpStatement statement = new HttpStatement(instance.getRequestUrl(), commandType, false);

        String requestHeaders = instance.getRequestHeaders();
        transformTaskLog.setRequestHeaders(requestHeaders);

        String requestBody = instance.getTargetData();
        transformTaskLog.setRequestBody(requestBody);

        Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
        Map<String, Object> paramMap = JsonUtils.getJson().toMap(requestBody, Object.class);

        LocalDateTime startTime = LocalDateTime.now();

        try {
            log.debug("开始执行HTTP请求: {} {}", commandType, instance.getRequestUrl());

            String responseBody = executor.exec(statement, headerMap, paramMap);
            transformTaskLog.setResponseBody(responseBody);

            Map<String, Object> responseMap = JsonUtils.getJson().toMap(responseBody, Object.class);
            R responseResult = dataSchemaDefinitionResolver.responseToResult(instance.getTargetResponseSchemaDefinition(), responseMap);

            LocalDateTime endTime = LocalDateTime.now();
            long duration = ChronoUnit.MILLIS.between(startTime, endTime);

            TaskExecutionResult result = new TaskExecutionResult(
                    instance.getTaskId(),
                    instance.getTargetModelCode(),
                    instance.getTargetModelName(),
                    responseResult.isSuccess(),
                    responseResult.getErrorCode(),
                    responseResult.getErrorMessage(),
                    responseResult.getResult(),
                    duration,
                    startTime,
                    endTime
            );

            if (responseResult.isSuccess()) {
                log.debug("HTTP请求成功: {} {}, 耗时 {}ms",
                        commandType,
                        instance.getRequestUrl(),
                        duration
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
                transformTaskLog.setErrorMessage("");
                transformTaskLog.setErrorCode("");
            } else {
                log.warn("HTTP请求失败: {} {}, 错误码: {}, 错误信息: {}",
                        commandType,
                        instance.getRequestUrl(),
                        responseResult.getErrorCode(),
                        responseResult.getErrorMessage()
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
                transformTaskLog.setErrorCode(responseResult.getErrorCode());
                transformTaskLog.setErrorMessage(responseResult.getErrorMessage());
            }

            transformTaskLog.setResponseTime(endTime);
            transformTaskLog.setDuration(duration);

            return result;
        } catch (RetrofitException e) {
            log.error("执行HTTP请求时发生异常: {} {}", commandType, instance.getRequestUrl(), e);
            LocalDateTime endTime = LocalDateTime.now();
            long duration = ChronoUnit.MILLIS.between(startTime, endTime);
            transformTaskLog.setErrorCode(ExceptionErrorCode.FAILURE.getErrorCode());
            transformTaskLog.setErrorMessage("执行请求时发生异常: " + e.getMessage());
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            transformTaskLog.setResponseTime(endTime);
            transformTaskLog.setDuration(duration);
            return new TaskExecutionResult(
                    instance.getTaskId(),
                    instance.getTargetModelCode(),
                    instance.getTargetModelName(),
                    false,
                    ExceptionErrorCode.FAILURE.getErrorCode(),
                    "执行请求时发生异常: " + e.getMessage(),
                    null,
                    duration,
                    startTime,
                    endTime
            );
        }
    }

    private TaskExecutionResult createFailedResult(TransformTaskInstance instance, String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        return new TaskExecutionResult(
                instance.getTaskId(),
                instance.getTargetModelCode(),
                instance.getTargetModelName(),
                false,
                errorCode,
                errorMessage,
                null,
                0,
                now,
                now
        );
    }

    private void updateTaskStatus(TransformTaskInstance instance, int status) {
        instance.setStatus(status);
        instance.setUpdatedAt(LocalDateTime.now());
    }

    private void saveTaskStatusAndLogs(List<TransformTaskInstance> taskInstances, List<TransformTaskLog> taskLogs) {
        if (!CollectionUtils.isEmpty(taskInstances)) {
            try {
                transformTaskInstanceRepository.updateBatchById(taskInstances);
                log.debug("成功批量更新 {} 个任务实例状态", taskInstances.size());
                meterRegistry.counter("task.status.update.success").increment(taskInstances.size());
            } catch (Exception e) {
                log.error("批量更新任务实例状态失败", e);
                meterRegistry.counter("task.status.update.failure").increment();
            }
        }

        if (!CollectionUtils.isEmpty(taskLogs)) {
            try {
                transformTaskLogRepository.saveBatch(taskLogs);
                log.debug("成功保存 {} 条任务日志", taskLogs.size());
                meterRegistry.counter("task.log.save.success").increment(taskLogs.size());
            } catch (Exception e) {
                log.error("保存任务日志失败", e);
                meterRegistry.counter("task.log.save.failure").increment();
            }
            for (TransformTaskLog taskLog : taskLogs) {
                alarmSendNoticeService.sendNotice(taskLog);
            }
        }
    }

    @PreDestroy
    public void shutdown() {
        log.info("开始关闭任务执行线程池...");
        if (taskExecutor != null && !taskExecutor.isShutdown()) {
            taskExecutor.shutdown();
            try {
                if (!taskExecutor.awaitTermination(30, TimeUnit.SECONDS)) {
                    taskExecutor.shutdownNow();
                    log.warn("任务执行线程池强制关闭");
                } else {
                    log.info("任务执行线程池已优雅关闭");
                }
            } catch (InterruptedException e) {
                taskExecutor.shutdownNow();
                log.warn("关闭线程池时被中断", e);
            }
        }

        // 输出性能统计信息
        long totalRequestsValue = totalRequests.get();
        if (totalRequestsValue > 0) {
            log.info("过滤器性能统计: 总请求数={}, 成功率={}%, 平均耗时={}ms",
                    totalRequestsValue,
                    (double) totalSuccess.get() / totalRequestsValue * 100,
                    totalExecutionTime.get() / totalRequestsValue
            );
        }
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 5;
    }
}
