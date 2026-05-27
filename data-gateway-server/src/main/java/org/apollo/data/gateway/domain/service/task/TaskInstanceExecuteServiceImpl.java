package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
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
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.apollo.gateway.common.enums.TaskTypeEnum;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;

/**
 * 任务实例执行 服务实现类（MongoDB）
 *
 * @author zhouxinlei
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
    @Autowired
    private MongoTemplate mongoTemplate;

    @Override
    public R executeData(TaskInstanceExecuteDTO executeDto) {
        Long id = executeDto.getId();
        TransformTaskInstanceDocument instance = mongoTemplate.findById(id, TransformTaskInstanceDocument.class);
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
        TransformTaskLogDocument transformTaskLog = buildTaskLog(requestUrl, instance, transformTask, startTime);
        boolean executeSuccess;
        String errorCode = null;
        String errorMessage = null;

        try {
            String requestHeaders = executeDto.getRequestHeaders();
            String requestBody = executeDto.getTargetData();
            Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
            Map<String, Object> paramMap = JsonUtils.getJson().toMap(requestBody, Object.class);
            transformTaskLog.setRequestHeaders(JsonUtils.getJson().toJson(headerMap));
            transformTaskLog.setRequestBody(JsonUtils.getJson().toJson(paramMap));

            String rpcResult = executeRpcCall(executeDto, instance, headerMap, paramMap, transformTask.getTargetAppName());
            R rpcResponse = processRpcResponse(rpcResult, api.getResponseStructureDefinition(), transformTaskLog, instance);
            executeSuccess = rpcResponse.isSuccess();
            if (!executeSuccess) {
                errorCode = rpcResponse.getErrorCode();
                errorMessage = rpcResponse.getErrorMessage();
            }
        } catch (Exception e) {
            executeSuccess = false;
            errorCode = ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode();
            errorMessage = e.getMessage();
            handleExecutionFailure(transformTaskLog, instance, startTime, errorCode, errorMessage);
            log.error("执行HTTP请求异常: {} {} | 原因: {}", instance.getRequestMethod(), requestUrl, e.getMessage(), e);
        }

        handleExecutionResult(instance, transformTaskLog);
        return executeSuccess
                ? R.success(Boolean.TRUE)
                : R.failDetail(
                StringUtils.defaultString(errorCode, ExceptionErrorCode.RPC_SERVICE_EXCEPTION.getErrorCode()),
                StringUtils.defaultString(errorMessage, "任务执行失败")
        );
    }

    private TransformTaskLogDocument buildTaskLog(String requestUrl, TransformTaskInstanceDocument instance,
                                                   TransformTask transformTask, LocalDateTime requestTime) {
        TransformTaskLogDocument log = new TransformTaskLogDocument();
        log.setTenantId(instance.getTenantId());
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

    private String executeRpcCall(TaskInstanceExecuteDTO dto, TransformTaskInstanceDocument instance,
                                   Map<String, String> headers, Map<String, Object> params, String targetAppName) {
        HttpCommandType cmdType = HttpCommandType.get(instance.getRequestMethod());
        ArgumentAssert.notNull(cmdType, "无效的请求方法: " + instance.getRequestMethod());
        RpcTypeEnum rpcType = RpcTypeEnum.get(dto.getRpcType());
        ArgumentAssert.notNull(rpcType, "未知RPC类型: " + dto.getRpcType());
        HttpStatement stmt = new HttpStatement(dto.getRequestUrl(), cmdType, false);
        RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
        ArgumentAssert.notNull(executor, "RPC执行器初始化失败: " + rpcType);
        return executor.exec(targetAppName, stmt, headers, params).block();
    }

    private R processRpcResponse(String rpcResult, String responseStructureDefinition,
                                  TransformTaskLogDocument transformTaskLog, TransformTaskInstanceDocument instance) {
        transformTaskLog.setResponseBody(rpcResult);
        Map<String, Object> respMap = JsonUtils.getJson().toMap(rpcResult, Object.class);
        R responseResult = dataSchemaDefinitionResolver.responseToResult(responseStructureDefinition, respMap);

        LocalDateTime endTime = LocalDateTime.now();
        long duration = ChronoUnit.MILLIS.between(transformTaskLog.getRequestTime(), endTime);
        transformTaskLog.setResponseTime(endTime);
        transformTaskLog.setDuration(duration);

        if (responseResult.isSuccess()) {
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
            instance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        } else {
            transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            transformTaskLog.setErrorCode(responseResult.getErrorCode());
            transformTaskLog.setErrorMessage(responseResult.getErrorMessage());
            instance.setStatus(TaskStatusEnum.FAILED.getCode());
        }
        return responseResult;
    }

    private void handleExecutionFailure(TransformTaskLogDocument taskLog, TransformTaskInstanceDocument instance,
                                         LocalDateTime startTime, String errorCode, String errorMsg) {
        LocalDateTime now = LocalDateTime.now();
        taskLog.setResponseTime(now);
        taskLog.setDuration(ChronoUnit.MILLIS.between(startTime, now));
        taskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
        taskLog.setErrorCode(errorCode);
        taskLog.setErrorMessage(errorMsg);
        instance.setStatus(TaskStatusEnum.FAILED.getCode());
    }

    public void handleExecutionResult(TransformTaskInstanceDocument instance, TransformTaskLogDocument taskLog) {
        int newRetryCount = Optional.ofNullable(instance.getRetryCount()).orElse(0) + 1;

        LocalDateTime expireAt = LocalDateTime.now();
        // 1. 更新关联订单任务状态
        updateOrderTaskStatus(instance.getId(), instance.getStatus());

        // 2. 更新任务实例
        Query updateQuery = new Query(Criteria.where("id").is(instance.getId()));
        Update update = new Update()
                .set("status", instance.getStatus())
                .set("expireAt", expireAt)
                .set("retryCount", newRetryCount);
        mongoTemplate.updateFirst(updateQuery, update, TransformTaskInstanceDocument.class);

        // 3. 保存执行日志
        taskLog.setExpireAt(expireAt);
        transformTaskLogRepository.save(taskLog);
    }

    private void updateOrderTaskStatus(Long instanceId, Integer taskStatus) {
        OrderInstanceTaskDataDocument taskData = orderInstanceTaskDataRepository.getByTaskInstanceId(instanceId);
        if (taskData == null) {
            return;
        }

        OrderInstanceTaskDocument orderInstanceTask = orderInstanceTaskRepository.findById(taskData.getOrderInstanceTaskId()).orElse(null);
        if (orderInstanceTask == null) {
            return;
        }

        orderInstanceTask.setTaskStatus(taskStatus);
        orderInstanceTask.setTaskComment(TaskStatusEnum.SUCCESS.getCode().equals(taskStatus) ? "推送成功" : "推送失败");

        if (TaskStatusEnum.SUCCESS.getCode().equals(taskStatus)
                && TaskTypeEnum.END_TASK.getCode().equals(orderInstanceTask.getTaskType())) {
            OrderInstanceDocument orderUpdate = orderInstanceRepository.findById(orderInstanceTask.getOrderInstanceId()).orElse(null);
            if (orderUpdate != null) {
                orderUpdate.setOrderStatus(true);
                orderInstanceRepository.save(orderUpdate);
            }
        }

        orderInstanceTaskRepository.save(orderInstanceTask);
    }
}
