package org.apollo.data.gateway.domain.service.task;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.mongodb.client.result.UpdateResult;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import com.github.sparkzxl.core.context.RequestContextHelper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.util.NetworkUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.task.TaskInstanceExecuteService;
import org.apollo.data.gateway.domain.model.dto.task.TaskInstanceExecuteDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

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

    private final TransformTaskRepository transformTaskRepository;
    private final TransformTaskLogRepository transformTaskLogRepository;
    private final ApiRepository apiRepository;
    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
    @Autowired
    private MongoTemplate mongoTemplate;
    @Autowired
    private WorkflowRuntimeProgressService workflowRuntimeProgressService;

    @Override
    @DistributedLock(
            name = "task-instance-execute",
            keys = "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).taskInstanceKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId(), #executeDto.id)",
            expire = 120_000,
            acquireTimeout = 3_000,
            failureStrategy = ManagementLockFailureStrategy.class
    )
    public R executeData(TaskInstanceExecuteDTO executeDto) {
        Long id = executeDto.getId();
        // CR-1 越权防护：执行入口按 ID 读取必须限定当前租户，跨租户 ID 与不存在统一按「任务实例不存在」拒绝防探测
        String tenantId = RequestLocalContextHolder.getTenantId();
        Query instanceQuery = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId));
        TransformTaskInstanceDocument instance = mongoTemplate.findOne(instanceQuery, TransformTaskInstanceDocument.class);
        ArgumentAssert.notNull(instance, "任务实例不存在");

        // W-07 防重跑：CAS 状态机 {1待处理,4失败} → 2处理中，仅一次并发胜出才执行；retryCount 原子自增
        Query casQuery = new Query(Criteria.where("id").is(id).and("tenantId").is(tenantId)
                .and("status").in(List.of(TaskStatusEnum.IN_HAND.getCode(), TaskStatusEnum.FAILED.getCode())));
        Update casUpdate = new Update()
                .set("status", TaskStatusEnum.HANDING.getCode())
                .inc("retryCount", 1);
        UpdateResult casResult = mongoTemplate.updateFirst(casQuery, casUpdate, TransformTaskInstanceDocument.class);
        ArgumentAssert.isTrue(casResult.getModifiedCount() == 1, "任务实例当前状态不允许执行");

        // 查询关联转换任务配置
        String taskId = instance.getTaskId();
        TransformTask transformTask = transformTaskRepository.getByTaskId(taskId);
        // 关联任务配置缺失时同样按「任务实例不存在」拒绝，避免空指针 500 与存在性探测
        ArgumentAssert.notNull(transformTask, "任务实例不存在");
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
            transformTaskLog.setRequestHeaders(requestHeaders);
            transformTaskLog.setRequestBody(requestBody);

            String rpcResult = executeRpcCall(executeDto, instance, headerMap, paramMap, transformTask.getTargetAppName());
            R rpcResponse = handleTaskRpcResponseResult(rpcResult, api.getResponseResultSchema(), transformTaskLog, instance);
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
        // 执行完成后推进工作流任务节点状态（未绑定工作流的普通任务会被安全跳过）
        workflowRuntimeProgressService.progressByTaskInstances(List.of(instance), List.of(transformTaskLog));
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
        HttpServletRequest servletRequest = RequestContextHelper.currentHttpServletRequest();
        String clientIp = NetworkUtil.getIpAddress(servletRequest);
        log.setIpAddress(clientIp);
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

    private R handleTaskRpcResponseResult(String rpcResult,
                                          String responseResultSchema,
                                          TransformTaskLogDocument transformTaskLog,
                                          TransformTaskInstanceDocument instance) {
        transformTaskLog.setResponseBody(rpcResult);
        Map<String, Object> respMap = JsonUtils.getJson().toMap(rpcResult, Object.class);
        R responseResult = dataSchemaDefinitionResolver.resolveResponseModel(responseResultSchema, respMap);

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
        LocalDateTime now = LocalDateTime.now();
        // 1. 更新任务实例（更新条件限定租户，防止跨租户 ID 命中；retryCount 已在执行入口 CAS 中 $inc，此处不再回写）
        Query updateQuery = new Query(Criteria.where("id").is(instance.getId()).and("tenantId").is(instance.getTenantId()));
        Update update = new Update().set("status", instance.getStatus()).set("updatedAt", now);
        mongoTemplate.updateFirst(updateQuery, update, TransformTaskInstanceDocument.class);

        // 2. 保存执行日志
        if (taskLog.getCreatedAt() == null) {
            taskLog.setCreatedAt(now);
        }
        transformTaskLogRepository.save(taskLog);
    }
}
