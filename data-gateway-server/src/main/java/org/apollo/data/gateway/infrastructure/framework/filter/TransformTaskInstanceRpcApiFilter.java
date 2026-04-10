package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.store.TaskRuntimeStoreService;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.thread.ThreadPoolExecutorFactory;
import org.phoenix.core.util.NetworkUtil;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例RPC请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceRpcApiFilter implements ApiFilter, Ordered {

    /**
     * 批量任务执行超时时间（秒）
     */
    private static final int BATCH_TIMEOUT_SECONDS = 30;

    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            4,
            8,
            5,
            100, "http-routing-thread-pool", new ThreadPoolExecutor.CallerRunsPolicy());

    @Autowired
    private TaskRuntimeStoreService taskRuntimeStoreService;

    // 性能监控指标
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);

    public TransformTaskInstanceRpcApiFilter() {
    }

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = IdUtil.fastSimpleUUID();
            MDC.put("traceId", traceId);
        }
        String clientIp = NetworkUtil.getIpAddress(exchange.getRequest());
        List<TransformTaskInstanceDocument> taskInstances = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        ArgumentAssert.notEmpty(taskInstances, "任务实例不能为空");

        OrderData orderData = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA);

        LocalDateTime batchStartTime = LocalDateTime.now();
        totalRequests.incrementAndGet();
        List<TransformTaskLogDocument> taskLogs = new ArrayList<>();
        Map<String, CompletableFuture<TaskExecutionResult>> futureMap = new ConcurrentHashMap<>();
        // 并行执行多个任务实例
        for (TransformTaskInstanceDocument instance : taskInstances) {
            String targetModelCode = instance.getTargetModelCode();
            String executionId = instance.getTargetModelCode()
                    .concat("-").concat(instance.getTaskId())
                    .concat("-").concat(String.valueOf(instance.getId()));

            // 使用 CompletableFuture 执行任务
            CompletableFuture<TaskExecutionResult> future = CompletableFuture.supplyAsync(() -> {
                log.debug("开始执行任务实例: {}", executionId);

                try {
                    return executeTaskInstance(instance, taskLogs, clientIp);
                } catch (Exception e) {
                    log.error("执行任务实例 {} 时发生异常: {}", targetModelCode, e.getMessage());

                    // 创建失败结果
                    return createFailedResult(
                            instance,
                            ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                            e.getMessage()
                    );
                }
            }, executorService);
            futureMap.put(targetModelCode, future);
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
            // 添加超时机制，避免长时间阻塞
            batchResult = batchResultFuture.get(BATCH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            long batchDuration = ChronoUnit.MILLIS.between(batchStartTime, LocalDateTime.now());
            totalExecutionTime.addAndGet(batchDuration);

            log.info("批次任务执行完成: 成功={}, 失败={}, 总耗时={}ms",
                    batchResult.getSuccessCount(),
                    batchResult.getFailedCount(),
                    batchDuration
            );
        } catch (TimeoutException e) {
            log.error("批次任务执行超时（{}秒），取消所有未完成的任务", BATCH_TIMEOUT_SECONDS);
            // 取消所有未完成的任务
            batchResultFuture.cancel(true);
            Thread.currentThread().interrupt();

            // 创建超时错误结果
            Map<String, TaskExecutionResult> timeoutResultMap = new HashMap<>();
            TaskExecutionResult timeoutResult = new TaskExecutionResult(
                    null,
                    null,
                    null,
                    false,
                    ExceptionErrorCode.TIME_OUT_ERROR.getErrorCode(),
                    "批次任务执行超时",
                    null,
                    0,
                    batchStartTime,
                    LocalDateTime.now()
            );
            timeoutResultMap.put("timeout_error", timeoutResult);

            batchResult = new BatchTaskExecutionResult(
                    UUID.randomUUID().toString(),
                    batchStartTime,
                    timeoutResultMap,
                    0,
                    1
            );
            totalFailed.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("批次任务执行被中断", e);

            // 创建中断错误结果
            Map<String, TaskExecutionResult> interruptedResultMap = new HashMap<>();
            TaskExecutionResult interruptedResult = new TaskExecutionResult(
                    null,
                    null,
                    null,
                    false,
                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                    "批次任务执行被中断",
                    null,
                    0,
                    batchStartTime,
                    LocalDateTime.now()
            );
            interruptedResultMap.put("interrupted_error", interruptedResult);

            batchResult = new BatchTaskExecutionResult(
                    UUID.randomUUID().toString(),
                    batchStartTime,
                    interruptedResultMap,
                    0,
                    1
            );
            totalFailed.incrementAndGet();
        } catch (ExecutionException e) {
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
        }

        taskRuntimeStoreService.saveRuntimeData(orderData, taskInstances, taskLogs);
        // 返回统一封装的结果
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR, batchResult);
        return chain.filter(exchange);
    }

    private TaskExecutionResult executeTaskInstance(TransformTaskInstanceDocument instance,
                                                    List<TransformTaskLogDocument> taskLogs,
                                                    String clientIp) {
        LocalDateTime startTime = LocalDateTime.now();
        TransformTaskLogDocument transformTaskLog = new TransformTaskLogDocument();
        transformTaskLog.setTenantId(instance.getTenantId());
        transformTaskLog.setIpAddress(clientIp);
        transformTaskLog.setRequestId(IdUtil.getSnowflakeNextId());
        transformTaskLog.setTaskId(instance.getTaskId());
        transformTaskLog.setInstanceId(instance.getId());
        transformTaskLog.setModelCode(instance.getTargetModelCode());
        transformTaskLog.setModelName(instance.getTargetModelName());
        String requestUrl = instance.getRequestUrl();
        transformTaskLog.setRequestUrl(requestUrl);
        transformTaskLog.setRequestMethod(instance.getRequestMethod());
        transformTaskLog.setRequestTime(startTime);

        try {
            RpcTypeEnum rpcType = RpcTypeEnum.get(instance.getRpcType());
            ArgumentAssert.notNull(rpcType, "未知RPC类型");

            RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
            HttpCommandType commandType = HttpCommandType.get(instance.getRequestMethod());
            HttpStatement statement = new HttpStatement(requestUrl, commandType, false);

            String requestHeaders = instance.getRequestHeaders();
            transformTaskLog.setRequestHeaders(requestHeaders);

            String requestBody = instance.getTargetData();
            transformTaskLog.setRequestBody(requestBody);

            Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
            Map<String, Object> paramMap = JsonUtils.getJson().toMap(requestBody, Object.class);

            log.debug("开始执行HTTP请求: {} {}", commandType, requestUrl);

            String responseBody = executor.exec(instance.getTargetAppName(), statement, headerMap, paramMap);
            transformTaskLog.setResponseBody(responseBody);

            Map<String, Object> responseMap = JsonUtils.getJson().toMap(responseBody, Object.class);
            R responseResult = dataSchemaDefinitionResolver.responseToResult(instance.getTargetResponseStructureDefinition(), responseMap);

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
                        requestUrl,
                        duration
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
                // 成功状态
                updateTaskStatus(instance, TaskStatusEnum.SUCCESS);
            } else {
                log.warn("HTTP请求失败: {} {}, 错误码: {}, 错误信息: {}",
                        commandType,
                        requestUrl,
                        responseResult.getErrorCode(),
                        responseResult.getErrorMessage()
                );

                transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
                transformTaskLog.setErrorCode(responseResult.getErrorCode());
                transformTaskLog.setErrorMessage(responseResult.getErrorMessage());
                // 失败状态
                updateTaskStatus(instance, TaskStatusEnum.FAILED);
            }

            transformTaskLog.setResponseTime(endTime);
            transformTaskLog.setDuration(duration);
            taskLogs.add(transformTaskLog);

            return result;
        } catch (Exception e) {
            log.error("执行HTTP请求时发生异常: {} {} {}", instance.getRequestMethod(), requestUrl, e.getMessage());
            long duration = ChronoUnit.MILLIS.between(startTime, LocalDateTime.now());

            TaskExecutionResult result = new TaskExecutionResult(
                    instance.getTaskId(),
                    instance.getTargetModelCode(),
                    instance.getTargetModelName(),
                    false,
                    ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                    e.getMessage(),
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
            updateTaskStatus(instance, TaskStatusEnum.FAILED);
            return result;
        }
    }

    private TaskExecutionResult createFailedResult(TransformTaskInstanceDocument instance, String errorCode, String errorMessage) {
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

    private void updateTaskStatus(TransformTaskInstanceDocument instance, TaskStatusEnum taskStatusEnum) {
        instance.setStatus(taskStatusEnum.getCode());
        instance.setUpdatedAt(LocalDateTime.now());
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
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_FILTER.getOrder();
    }
}
