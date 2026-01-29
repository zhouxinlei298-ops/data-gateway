package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.order.OrderData;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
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
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.apollo.gateway.common.enums.TaskTypeEnum;
import org.jetbrains.annotations.NotNull;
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
    private OrderInstanceRepository orderInstanceRepository;
    @Autowired
    private OrderInstanceTaskRepository orderInstanceTaskRepository;
    @Autowired
    private OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

    private final ExecutorService executorService = ThreadPoolExecutorFactory.getThreadPoolExecutor(
            4,
            8,
            5,
            100, "http-routing-thread-pool", new ThreadPoolExecutor.CallerRunsPolicy());

    // 性能监控指标
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalSuccess = new AtomicLong(0);
    private final AtomicLong totalFailed = new AtomicLong(0);
    private final AtomicLong totalExecutionTime = new AtomicLong(0);

    public TaskInstanceHttpRoutingApiFilter() {
    }

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = IdUtil.fastSimpleUUID();
            MDC.put("traceId", traceId);
        }
        String clientIp = NetworkUtil.getIpAddress(exchange.getRequest());
        List<TransformTaskInstance> taskInstances = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        ArgumentAssert.notEmpty(taskInstances, "任务实例不能为空");

        OrderData orderData = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_ORDER_DATA);

        LocalDateTime batchStartTime = LocalDateTime.now();
        totalRequests.incrementAndGet();
        List<TransformTaskLog> taskLogs = new ArrayList<>();
        Map<String, CompletableFuture<TaskExecutionResult>> futureMap = new ConcurrentHashMap<>();
        // 并行执行多个任务实例
        for (TransformTaskInstance instance : taskInstances) {
            String modelCode = instance.getTargetModelCode();
            String executionId = instance.getTargetModelCode()
                    .concat("-").concat(instance.getTaskId())
                    .concat("-").concat(String.valueOf(instance.getId()));

            // 使用 CompletableFuture 执行任务
            CompletableFuture<TaskExecutionResult> future = CompletableFuture.supplyAsync(() -> {
                log.debug("开始执行任务实例: {}", executionId);

                try {
                    return executeTaskInstance(instance, taskLogs, clientIp);
                } catch (Exception e) {
                    log.error("执行任务实例 {} 时发生异常: {}", modelCode, e.getMessage());

                    // 创建失败结果
                    return createFailedResult(
                            instance,
                            ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode(),
                            e.getMessage()
                    );
                }
            }, executorService);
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
        }

        // 批量更新任务状态和保存日志
        saveTaskStatusAndLogs(orderData, taskInstances, taskLogs);

        // 返回统一封装的结果
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR, batchResult);
        return chain.filter(exchange);
    }

    private TaskExecutionResult executeTaskInstance(TransformTaskInstance instance,
                                                    List<TransformTaskLog> taskLogs,
                                                    String clientIp) {
        LocalDateTime startTime = LocalDateTime.now();
        TransformTaskLog transformTaskLog = new TransformTaskLog();
        transformTaskLog.setIpAddress(clientIp);
        transformTaskLog.setRequestId(IdUtil.getSnowflakeNextId());
        transformTaskLog.setMonth(LocalDate.now());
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
                totalSuccess.incrementAndGet();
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
                totalFailed.incrementAndGet();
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
            totalFailed.incrementAndGet();
            return result;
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

    private void updateTaskStatus(TransformTaskInstance instance, TaskStatusEnum taskStatusEnum) {
        instance.setStatus(taskStatusEnum.getCode());
        instance.setUpdatedAt(LocalDateTime.now());
    }

    private void saveTaskStatusAndLogs(OrderData orderData,
                                       List<TransformTaskInstance> taskInstances,
                                       List<TransformTaskLog> taskLogs) {
        if (CollectionUtils.isNotEmpty(taskInstances)) {
            try {
                transformTaskInstanceRepository.saveBatch(taskInstances);
                log.debug("成功批量更新 {} 个任务实例状态", taskInstances.size());
            } catch (Exception e) {
                log.error("批量更新任务实例状态失败", e);
            }
            if (orderData != null && orderData.getOrderInstanceTask() != null && orderData.getOrderInstance() != null) {
                try {
                    OrderInstanceTask orderInstanceTask = orderData.getOrderInstanceTask();
                    boolean hasFailure = taskInstances.stream().anyMatch(x -> x.getStatus() != null && x.getStatus() == TaskStatusEnum.FAILED.getCode());
                    if (hasFailure) {
                        orderInstanceTask.setTaskStatus(TaskStatusEnum.FAILED.getCode());
                        orderInstanceTask.setTaskComment("推送失败");
                    } else {
                        orderInstanceTask.setTaskStatus(TaskStatusEnum.SUCCESS.getCode());
                        orderInstanceTask.setTaskComment("推送成功");
                        orderInstanceTask.setFinishTime(LocalDateTime.now());
                    }
                    List<Long> taskInstanceIdList = taskInstances.stream().map(TransformTaskInstance::getId).collect(Collectors.toList());
                    List<OrderInstanceTaskData> orderInstanceTaskDataList = getOrderInstanceTaskDataList(taskInstanceIdList, orderInstanceTask);
                    OrderInstance orderInstance = orderData.getOrderInstance();
                    if (orderInstanceTask.getTaskType() != null
                            && orderInstanceTask.getTaskType() == TaskTypeEnum.END_TASK.getCode()
                            && !hasFailure) {
                        OrderInstance updateData = new OrderInstance();
                        updateData.setId(orderInstance.getId());
                        updateData.setOrderStatus(true);
                        orderInstanceRepository.updateById(updateData);
                        log.debug("订单实例 {} 状态已更新为完成", orderInstance.getId());
                    }
                    // 持久化任务状态
                    orderInstanceTaskRepository.updateById(orderInstanceTask);
                    orderInstanceTaskDataRepository.saveBatch(orderInstanceTaskDataList);
                } catch (Exception e) {
                    log.error("更新订单任务状态失败 | orderId: {}", orderData.getOrderInstance() != null ? orderData.getOrderInstance().getId() : "N/A", e);
                }
            }
        }
        // ===== 5. 日志处理与告警通知 =====
        if (CollectionUtils.isNotEmpty(taskLogs)) {
            try {
                transformTaskLogRepository.saveBatch(taskLogs);
                log.debug("成功保存 {} 条任务日志", taskLogs.size());
            } catch (Exception e) {
                log.error("保存任务日志失败", e);
            }
            // 异步/隔离发送通知，避免单条失败阻断整体
            CompletableFuture.runAsync(() -> taskLogs.forEach(taskLog -> {
                try {
                    alarmSendNoticeService.sendNotice(taskLog);
                } catch (Exception e) {
                    log.warn("发送告警通知失败 | logId: {}", taskLog.getId(), e);
                }
            }), executorService);
        }
    }

    /**
     * 组装获取订单实例任务数据
     *
     * @param taskInstanceIdList 任务实例ID集合
     * @param orderInstanceTask  订单实例任务
     * @return List<OrderInstanceTaskData>
     */
    private List<OrderInstanceTaskData> getOrderInstanceTaskDataList(List<Long> taskInstanceIdList, OrderInstanceTask orderInstanceTask) {
        List<OrderInstanceTaskData> orderInstanceTaskDataList = Lists.newArrayList();
        for (Long taskInstanceId : taskInstanceIdList) {
            OrderInstanceTaskData orderInstanceTaskData = new OrderInstanceTaskData();
            orderInstanceTaskData.setOrderInstanceTaskId(orderInstanceTask.getId());
            orderInstanceTaskData.setTaskInstanceId(taskInstanceId);
            orderInstanceTaskDataList.add(orderInstanceTaskData);
        }
        return orderInstanceTaskDataList;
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
        return Integer.MIN_VALUE + 5;
    }
}
