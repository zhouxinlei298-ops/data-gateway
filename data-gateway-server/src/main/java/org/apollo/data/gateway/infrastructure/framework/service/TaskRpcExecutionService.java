package org.apollo.data.gateway.infrastructure.framework.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import com.github.sparkzxl.core.support.code.ExceptionErrorCode;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * description: 单任务 RPC 执行服务
 * 负责执行单个任务实例的 RPC 调用、日志构建和状态更新
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Service
public class TaskRpcExecutionService {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final TypeReference<Map<String, String>> STRING_MAP_TYPE_REFERENCE =
            new TypeReference<>() {
            };

    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    /**
     * 响应式执行单个任务实例
     *
     * @param instance 任务实例
     * @param clientIp 客户端 IP
     * @return Mono<TaskExecutionOutcome> 包含执行结果和日志
     */
    public Mono<TaskExecutionOutcome> execute(TransformTaskInstanceDocument instance,
                                              String clientIp) {
        LocalDateTime startTime = LocalDateTime.now();
        TransformTaskLogDocument taskLog = buildTaskLog(instance, clientIp, startTime);
        String requestUrl = instance.getRequestUrl();

        // 构建 RPC 请求
        RpcTypeEnum rpcType = RpcTypeEnum.get(instance.getRpcType());
        ArgumentAssert.notNull(rpcType, "未知RPC类型");

        RpcExecutor executor = dataSourceFactory.getExecutor(rpcType);
        HttpCommandType commandType = HttpCommandType.get(instance.getRequestMethod());
        HttpStatement statement = new HttpStatement(requestUrl, commandType, false);

        String requestHeaders = instance.getRequestHeaders();
        String requestBody = instance.getTargetData();
        taskLog.setRequestHeaders(requestHeaders);
        taskLog.setRequestBody(requestBody);

        // 响应式 RPC 调用链
        return prepareRpcRequest(requestHeaders, requestBody, commandType, requestUrl)
                .flatMap(preparedRequest -> executor.execForResponse(instance.getTargetAppName(), statement,
                        preparedRequest.headerMap(), preparedRequest.payload()))
                // 已知使用默认 parallel 池，属非热点链路，暂不动（见方案 4.2.4，性能优化 T5 范围界定）
                .publishOn(Schedulers.parallel())
                .map(rpcResponse -> {
                    taskLog.setResponseBody(rpcResponse.rawBody());

                    R responseResult = dataSchemaDefinitionResolver.resolveResponseModel(
                            instance.getTargetResponseModelDefinition(), rpcResponse.bodyMap());

                    LocalDateTime endTime = LocalDateTime.now();
                    long duration = ChronoUnit.MILLIS.between(startTime, endTime);

                    handleResponseResult(instance, taskLog, responseResult, commandType, requestUrl, duration);

                    taskLog.setResponseTime(endTime);
                    taskLog.setDuration(duration);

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

                    return new TaskExecutionOutcome(result, taskLog);
                })
                .onErrorResume(Exception.class, e -> {
                    TaskExecutionResult result = handleExecutionException(
                            instance, taskLog, requestUrl, startTime, e);
                    return Mono.just(new TaskExecutionOutcome(result, taskLog));
                });
    }

    private Mono<PreparedRpcRequest> prepareRpcRequest(String requestHeaders,
                                                       String requestBody,
                                                       HttpCommandType commandType,
                                                       String requestUrl) {
        return Mono.fromCallable(() -> {
                    Map<String, String> headerMap = parseHeaders(requestHeaders);
                    Object payload = parsePayload(requestBody);
                    log.debug("开始执行HTTP请求: {} {}", commandType, requestUrl);
                    return new PreparedRpcRequest(headerMap, payload);
                })
                // 已知使用默认 parallel 池，属非热点链路，暂不动（见方案 4.2.4，性能优化 T5 范围界定）
                .subscribeOn(Schedulers.parallel());
    }

    private Map<String, String> parseHeaders(String requestHeaders) throws JsonProcessingException {
        if (requestHeaders == null || requestHeaders.isBlank()) {
            return Map.of();
        }
        return OBJECT_MAPPER.readValue(requestHeaders, STRING_MAP_TYPE_REFERENCE);
    }

    private Object parsePayload(String requestBody) {
        if (requestBody == null || requestBody.isBlank()) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(requestBody, Object.class);
        } catch (JsonProcessingException e) {
            return requestBody;
        }
    }

    /**
     * 创建失败结果（用于 Flux flatMap fallback）
     */
    public TaskExecutionResult createFailedResult(TransformTaskInstanceDocument instance,
                                                  String errorCode,
                                                  String errorMessage) {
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

    private TransformTaskLogDocument buildTaskLog(TransformTaskInstanceDocument instance,
                                                  String clientIp,
                                                  LocalDateTime startTime) {
        TransformTaskLogDocument taskLog = new TransformTaskLogDocument();
        taskLog.setTenantId(instance.getTenantId());
        taskLog.setIpAddress(clientIp);
        taskLog.setRequestId(IdUtil.getSnowflakeNextId());
        taskLog.setTaskId(instance.getTaskId());
        taskLog.setInstanceId(instance.getId());
        taskLog.setModelCode(instance.getTargetModelCode());
        taskLog.setModelName(instance.getTargetModelName());
        taskLog.setRequestUrl(instance.getRequestUrl());
        taskLog.setRequestMethod(instance.getRequestMethod());
        taskLog.setRequestTime(startTime);
        return taskLog;
    }

    private void handleResponseResult(TransformTaskInstanceDocument instance,
                                      TransformTaskLogDocument taskLog,
                                      R responseResult,
                                      HttpCommandType commandType,
                                      String requestUrl,
                                      long duration) {
        if (responseResult.isSuccess()) {
            log.debug("HTTP请求成功: {} {}, 耗时 {}ms", commandType, requestUrl, duration);
            taskLog.setResponseStatus(HttpStatus.HTTP_OK);
            instance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        } else {
            log.warn("HTTP请求失败: {} {}, 错误码: {}, 错误信息: {}",
                    commandType, requestUrl, responseResult.getErrorCode(), responseResult.getErrorMessage());
            taskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
            taskLog.setErrorCode(responseResult.getErrorCode());
            taskLog.setErrorMessage(responseResult.getErrorMessage());
            instance.setStatus(TaskStatusEnum.FAILED.getCode());
        }
    }

    private TaskExecutionResult handleExecutionException(TransformTaskInstanceDocument instance,
                                                         TransformTaskLogDocument taskLog,
                                                         String requestUrl,
                                                         LocalDateTime startTime,
                                                         Exception e) {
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

        taskLog.setErrorCode(ExceptionErrorCode.INTERNAL_SERVER_ERROR.getErrorCode());
        taskLog.setErrorMessage(e.getMessage());
        taskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
        taskLog.setResponseTime(LocalDateTime.now());
        taskLog.setDuration(duration);
        instance.setStatus(TaskStatusEnum.FAILED.getCode());

        return result;
    }

    /**
     * 单次执行的结果载体，包含执行结果和日志
     */
    public record TaskExecutionOutcome(TaskExecutionResult result, TransformTaskLogDocument taskLog) {
    }

    private record PreparedRpcRequest(Map<String, String> headerMap, Object payload) {
    }

}
