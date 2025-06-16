package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.google.common.collect.Lists;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * description: 数据转换任务实例转发请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Component
public class TransformTaskInstanceSendForwardRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private TransformTaskInstanceRepository transformTaskInstanceRepository;
    @Autowired
    private TransformTaskLogRepository transformTaskLogRepository;
    @Autowired
    private DataSourceFactory dataSourceFactory;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        List<TransformTaskLog> transformTaskLogList = Lists.newArrayList();
        List<TransformTaskInstance> transformTaskInstanceList = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        for (TransformTaskInstance transformTaskInstance : Objects.requireNonNull(transformTaskInstanceList)) {
            RpcTypeEnum rpcTypeEnum = RpcTypeEnum.get(transformTaskInstance.getRpcType());
            ArgumentAssert.notNull(rpcTypeEnum, "未知RPC类型");
            RpcExecutor rpcExecutor = dataSourceFactory.getExecutor(rpcTypeEnum);
            HttpCommandType httpCommandType = HttpCommandType.get(transformTaskInstance.getRequestMethod());
            HttpStatement httpStatement = new HttpStatement(transformTaskInstance.getRequestUrl(), httpCommandType, false);
            String requestHeaders = transformTaskInstance.getRequestHeaders();
            TransformTaskLog transformTaskLog = new TransformTaskLog();
            transformTaskLog.setRequestId(IdUtil.getSnowflakeNextId());
            transformTaskLog.setTaskId(transformTaskInstance.getId());
            transformTaskLog.setInstanceId(transformTaskInstance.getId());
            transformTaskLog.setModelCode(transformTaskInstance.getTargetModelCode());
            transformTaskLog.setModelName(transformTaskInstance.getTargetModelName());
            transformTaskLog.setRequestUrl(transformTaskInstance.getRequestUrl());
            transformTaskLog.setRequestMethod(transformTaskInstance.getRequestMethod());
            Map<String, String> headerMap = JsonUtils.getJson().toMap(requestHeaders, String.class);
            transformTaskLog.setRequestHeaders(requestHeaders);
            String targetData = transformTaskInstance.getTargetData();
            transformTaskLog.setRequestBody(targetData);
            Map<String, Object> paramMap = JsonUtils.getJson().toMap(targetData, Object.class);
            LocalDateTime now = LocalDateTime.now();
            try {
                String execResult = rpcExecutor.exec(httpStatement, headerMap, paramMap);
                transformTaskLog.setRequestTime(now);
                transformTaskLog.setResponseBody(execResult);
                transformTaskLog.setResponseStatus(200);
                transformTaskInstance.setStatus(3);
                Map<String, Object> objectMap = JsonUtils.getJson().toMap(execResult, Object.class);
                R<Object> response = dataSchemaDefinitionResolver.responseToResult("", objectMap);
                if (response.isSuccess()) {
                    transformTaskLog.setResponseStatus(HttpStatus.HTTP_OK);
                    transformTaskInstance.setStatus(3);
                } else {
                    transformTaskLog.setResponseStatus(HttpStatus.HTTP_INTERNAL_ERROR);
                    transformTaskLog.setErrorCode(response.getErrorCode());
                    transformTaskLog.setErrorMessage(response.getErrorMessage());
                    transformTaskInstance.setStatus(2);
                }
            } catch (Exception e) {
                transformTaskLog.setErrorCode("500");
                transformTaskLog.setErrorMessage(e.getMessage());
                transformTaskLog.setResponseStatus(500);
                transformTaskInstance.setStatus(2);
            }
            LocalDateTime responseTime = LocalDateTime.now();
            transformTaskLog.setResponseTime(responseTime);
            long consumingTime = now.until(LocalDateTime.now(), ChronoUnit.MILLIS);
            transformTaskLog.setDuration(consumingTime);
            transformTaskLogList.add(transformTaskLog);
        }
        transformTaskInstanceRepository.updateBatchById(transformTaskInstanceList);
        transformTaskLogRepository.saveBatch(transformTaskLogList);
        return R.success(transformTaskLogList);
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 5;
    }
}
