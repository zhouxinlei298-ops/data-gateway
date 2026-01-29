package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TaskInstanceExecuteService;
import org.apollo.data.gateway.domain.model.dto.task.TaskInstanceExecuteDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.apollo.gateway.common.enums.TaskTypeEnum;
import org.phoenix.core.base.result.ExceptionErrorCode;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

/**
 * description: 任务实例执行 服务实现类
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-29 14:37
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskInstanceExecuteServiceImpl implements TaskInstanceExecuteService {


    private final TransformTaskInstanceRepository transformTaskInstanceRepository;
    private final TransformTaskRepository transformTaskRepository;
    private final TransformTaskLogRepository transformTaskLogRepository;
    private final ApiRepository apiRepository;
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

    @Override
    public R executeData(TaskInstanceExecuteDTO executeDto) {
        Long id = executeDto.getId();
        LocalDate month = executeDto.getMonth();
        TransformTaskInstance instance = transformTaskInstanceRepository.getOne(
                new LambdaQueryWrapper<TransformTaskInstance>()
                        .eq(TransformTaskInstance::getId, id)
                        .eq(TransformTaskInstance::getMonth, month));
        ArgumentAssert.notNull(instance, "任务实例不存在");

        // 查询关联转换任务配置
        String taskId = instance.getTaskId();
        TransformTask transformTask = transformTaskRepository.getByTaskId(taskId);
        String targetAppId = transformTask.getTargetAppId();
        String targetModelCode = transformTask.getTargetModelCode();
        Api api = apiRepository.getApiByModelCode(targetAppId, targetModelCode);
        ArgumentAssert.notNull(api, "API接口不存在");

        // ========== 初始化执行上下文 ==========
        LocalDateTime startTime = LocalDateTime.now();
        String requestUrl = executeDto.getRequestUrl();
        TransformTaskLog transformTaskLog = buildTaskLog(month, requestUrl, instance, transformTask, startTime);
        boolean executeSuccess;
        String errorCode = null;
        String errorMessage = null;

        try {
            // 解析并设置请求数据
            String requestHeaders = executeDto.getRequestHeaders();
            String requestBody = executeDto.getTargetData();
            Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
            Map<String, Object> paramMap = JsonUtils.getJson().toMap(requestBody, Object.class);
            transformTaskLog.setRequestHeaders(JsonUtils.getJson().toJson(headerMap));
            transformTaskLog.setRequestBody(JsonUtils.getJson().toJson(paramMap));

            // 执行RPC调用
            String rpcResult = executeRpcCall(executeDto,
                    instance,
                    headerMap,
                    paramMap,
                    transformTask.getTargetAppName());
            // 处理响应
            R rpcResponse = processRpcResponse(rpcResult,
                    api.getResponseStructureDefinition(),
                    transformTaskLog,
                    instance);
            executeSuccess = rpcResponse.isSuccess();
            if (!executeSuccess) {
                errorCode = rpcResponse.getErrorCode();
                errorMessage = rpcResponse.getErrorMessage();
            }
        } catch (Exception e) {
            executeSuccess = false;
            errorCode = ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode();
            errorMessage = e.getMessage();

            // 填充日志与实例状态
            handleExecutionFailure(transformTaskLog, instance, startTime, errorCode, errorMessage);
            log.error("执行HTTP请求异常: {} {} | 原因: {}", instance.getRequestMethod(), requestUrl, e.getMessage(), e);
        }

        handleExecutionResult(instance, transformTaskLog, executeDto.getMonth());
        return executeSuccess
                ? R.success(Boolean.TRUE)
                : R.failDetail(
                StringUtils.defaultString(errorCode, ExceptionErrorCode.RPC_SERVICE_EXCEPTION.getErrorCode()),
                StringUtils.defaultString(errorMessage, "任务执行失败")
        );
    }


    /**
     * 构建任务日志基础信息
     *
     * @param month         月份
     * @param requestUrl    请求地址
     * @param instance      任务实例
     * @param transformTask 转换任务
     * @param requestTime   请求时间
     * @return TransformTaskLog
     */
    private TransformTaskLog buildTaskLog(
            LocalDate month,
            String requestUrl,
            TransformTaskInstance instance,
            TransformTask transformTask,
            LocalDateTime requestTime) {
        TransformTaskLog log = new TransformTaskLog();
        log.setMonth(month);
        log.setRequestId(IdUtil.getSnowflakeNextId());
        log.setTaskId(instance.getTaskId());
        log.setInstanceId(instance.getId());
        log.setModelCode(transformTask.getTargetModelCode());
        log.setModelName(transformTask.getTargetModelName());
        log.setRequestUrl(requestUrl);
        log.setRequestMethod(instance.getRequestMethod());
        log.setRequestTime(requestTime);
        return log;
    }

    /**
     * 执行RPC调用
     *
     * @param dto           数据转换任务实例执行对象
     * @param instance      任务实例
     * @param headers       请求header
     * @param params        请求参数
     * @param targetAppName 应用名称
     * @return String
     */
    private String executeRpcCall(
            TaskInstanceExecuteDTO dto,
            TransformTaskInstance instance,
            Map<String, String> headers,
            Map<String, Object> params,
            String targetAppName) {

        HttpCommandType cmdType = HttpCommandType.get(instance.getRequestMethod());
        ArgumentAssert.notNull(cmdType, "无效的请求方法: " + instance.getRequestMethod());

        RpcTypeEnum rpcType = RpcTypeEnum.get(dto.getRpcType());
        ArgumentAssert.notNull(rpcType, "未知RPC类型: " + dto.getRpcType());

        HttpStatement stmt = new HttpStatement(dto.getRequestUrl(), cmdType, false);
        RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
        ArgumentAssert.notNull(executor, "RPC执行器初始化失败: " + rpcType);
        return executor.exec(targetAppName, stmt, headers, params);
    }


    /**
     * 处理RPC响应
     *
     * @param rpcResult                   RPC结果
     * @param responseStructureDefinition 响应结构定义（JSON Schema）
     * @param transformTaskLog            任务调用日志
     * @param transformTaskInstance       数据转换任务实例
     */
    private R processRpcResponse(
            String rpcResult,
            String responseStructureDefinition,
            TransformTaskLog transformTaskLog,
            TransformTaskInstance transformTaskInstance) {

        transformTaskLog.setResponseBody(rpcResult);
        Map<String, Object> respMap = JsonUtils.getJson().toMap(rpcResult, Object.class);
        R responseResult = dataSchemaDefinitionResolver.responseToResult(
                responseStructureDefinition, respMap
        );

        // 填充日志与状态
        LocalDateTime endTime = LocalDateTime.now();
        long duration = ChronoUnit.MILLIS.between(transformTaskLog.getRequestTime(), endTime);
        transformTaskLog.setResponseTime(endTime);
        transformTaskLog.setDuration(duration);

        if (responseResult.isSuccess()) {
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
            transformTaskInstance.setStatus(TaskStatusEnum.SUCCESS.getCode());
            log.debug("HTTP请求成功 | url: {}, 耗时: {}ms", transformTaskLog.getRequestUrl(), duration);
        } else {
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            transformTaskLog.setErrorCode(responseResult.getErrorCode());
            transformTaskLog.setErrorMessage(responseResult.getErrorMessage());
            transformTaskInstance.setStatus(TaskStatusEnum.FAILED.getCode());
            log.warn("HTTP业务失败 | url: {}, code: {}, msg: {}",
                    transformTaskLog.getRequestUrl(),
                    responseResult.getErrorCode(),
                    StringUtils.abbreviate(responseResult.getErrorMessage(), 100)
            );
        }
        return responseResult;
    }

    /**
     * 处理执行异常（填充日志与实例状态）
     *
     * @param taskLog   任务调用日志
     * @param instance  数据转换任务实例
     * @param startTime 开始时间
     * @param errorCode 异常编码
     * @param errorMsg  异常消息
     */
    private void handleExecutionFailure(
            TransformTaskLog taskLog,
            TransformTaskInstance instance,
            LocalDateTime startTime,
            String errorCode,
            String errorMsg) {
        LocalDateTime now = LocalDateTime.now();
        taskLog.setResponseTime(now);
        taskLog.setDuration(ChronoUnit.MILLIS.between(startTime, now));
        taskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
        taskLog.setErrorCode(errorCode);
        taskLog.setErrorMessage(errorMsg);
        instance.setStatus(TaskStatusEnum.FAILED.getCode());
    }

    /**
     * 处理执行结果
     *
     * @param instance 数据转换任务实例
     * @param taskLog  任务调用日志
     * @param month    年月
     */
    public void handleExecutionResult(
            TransformTaskInstance instance,
            TransformTaskLog taskLog,
            LocalDate month) {
        int newRetryCount = Optional.ofNullable(instance.getRetryCount()).orElse(0) + 1;
        // 1. 更新关联订单任务状态
        updateOrderTaskStatus(instance.getId(), instance.getStatus());
        // 2. 更新任务实例（使用条件更新，避免覆盖并发修改）
        transformTaskInstanceRepository.update(
                null,
                new LambdaUpdateWrapper<TransformTaskInstance>()
                        .eq(TransformTaskInstance::getId, instance.getId())
                        .eq(TransformTaskInstance::getMonth, month)
                        .set(TransformTaskInstance::getStatus, instance.getStatus())
                        .set(TransformTaskInstance::getRetryCount, newRetryCount)
        );

        // 3. 保存执行日志
        transformTaskLogRepository.save(taskLog);

        log.debug("执行结果持久化成功 | instanceId: {}, status: {}, retryCount: {}",
                instance.getId(), instance.getStatus(), newRetryCount);
    }

    /**
     * 更新订单任务状态（避免全量更新）
     *
     * @param instanceId 任务实例ID
     * @param taskStatus 任务状态
     */
    private void updateOrderTaskStatus(Long instanceId, Integer taskStatus) {
        OrderInstanceTaskData taskData = orderInstanceTaskDataRepository.getByTaskInstanceId(instanceId);
        if (taskData == null) {
            return;
        }

        OrderInstanceTask orderInstanceTask = orderInstanceTaskRepository.getById(taskData.getOrderInstanceTaskId());
        if (orderInstanceTask == null) {
            return;
        }

        // 仅更新必要字段
        OrderInstanceTask updateTask = new OrderInstanceTask();
        updateTask.setId(orderInstanceTask.getId());
        updateTask.setTaskStatus(taskStatus);
        updateTask.setTaskComment(TaskStatusEnum.SUCCESS.getCode().equals(taskStatus) ? "推送成功" : "推送失败");
        updateTask.setUpdatedAt(LocalDateTime.now());

        if (TaskStatusEnum.SUCCESS.getCode().equals(taskStatus)
                && TaskTypeEnum.END_TASK.getCode().equals(orderInstanceTask.getTaskType())) {
            // 仅更新订单完成状态（避免覆盖其他字段）
            OrderInstance orderUpdate = new OrderInstance();
            orderUpdate.setId(orderInstanceTask.getOrderInstanceId());
            orderUpdate.setOrderStatus(true);
            orderUpdate.setUpdatedAt(LocalDateTime.now());
            orderInstanceRepository.updateById(orderUpdate);
            log.debug("订单实例状态更新完成 | orderId: {}", orderInstanceTask.getOrderInstanceId());
        }

        orderInstanceTaskRepository.updateById(updateTask);
    }
}
