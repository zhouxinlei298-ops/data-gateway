package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例响应映射请求过滤器
 *
 * @author zhouxinlei
 * @since 2025-06-18 08:52:39
 */
@Component
@Slf4j
public class TaskInstanceTransformResponseApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        List<TaskResponseData> responseDataList = getResponseDataList(exchange);
        List<TaskRequestData> requestDataList = getRequestDataList(exchange);

        ArgumentAssert.notEmpty(requestDataList, "数据转换任务不能为空");

        Map<String, TaskResponseData> responseDataMap = mapResponseDataById(responseDataList);

        return requestDataList.stream()
                .map(taskRequestData -> processTask(exchange, taskRequestData, responseDataMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<TaskResponseData> getResponseDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST);
    }

    private List<TaskRequestData> getRequestDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
    }

    private Map<String, TaskResponseData> mapResponseDataById(List<TaskResponseData> responseDataList) {
        if (responseDataList == null) {
            return Collections.emptyMap();
        }
        return responseDataList.stream()
                .collect(Collectors.toMap(TaskResponseData::getTaskId, task -> task, (existing, replacement) -> existing));
    }

    private Object processTask(ServerApiDataExchange exchange,
                               TaskRequestData taskRequestData,
                               Map<String, TaskResponseData> responseDataMap) {
        TransformTask transformTask = taskRequestData.getTransformTask();
        TaskResponseData taskResponseData = responseDataMap.get(transformTask.getTaskId());

        ArgumentAssert.notNull(taskResponseData, "任务响应数据丢失,无法进行响应数据映射. TaskId: {}", transformTask.getTaskId());
        if (ObjectUtils.isEmpty(taskResponseData.getData())) {
            return taskResponseData;
        }
        DataTransformExecutor executor = getDataTransformExecutor(transformTask);

        if (shouldTransformResponse(transformTask)) {
            return processTransformedResponse(exchange, taskRequestData, taskResponseData, executor);
        } else {
            return executor.transformResponse(exchange, taskResponseData, null);
        }
    }

    private DataTransformExecutor getDataTransformExecutor(TransformTask task) {
        String executorCode = task.getResponseTransform()
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();

        return dataTransformExecutorFactory.getExecutor(executorCode);
    }

    private boolean shouldTransformResponse(TransformTask task) {
        return task.getResponseTransform();
    }

    private Object processTransformedResponse(ServerApiDataExchange exchange,
                                              TaskRequestData taskRequestData,
                                              TaskResponseData taskResponseData,
                                              DataTransformExecutor executor) {
        ApiData targetApiData = taskRequestData.getTargetApiData();
        decryptResponseData(targetApiData, taskRequestData, taskResponseData);
        List<ApiResponseField> responseFields = targetApiData.getResponseFields();
        ArgumentAssert.notNull(responseFields, "响应体结构字段集合配置为空");
        Object transformedResponse = executor.transformResponse(exchange, taskResponseData, responseFields);
        if (ObjectUtils.isEmpty(transformedResponse)) {
            return null;
        }
        return encryptTransformedResponse(targetApiData, taskRequestData.getTargetApplicationData(), transformedResponse);
    }

    private void decryptResponseData(ApiData targetApiData,
                                     TaskRequestData taskRequestData,
                                     TaskResponseData taskResponseData) {
        Object data = taskResponseData.getData();
        if (data instanceof String) {
            String decryptedData = ApiDataDecryptExecutor.decryptData(
                    targetApiData.getIsDecode(),
                    taskRequestData.getTargetApplicationData(),
                    Convert.toStr(data)
            );
            taskResponseData.setData(decryptedData);
        } else {
            log.error("暂不支持其他类型的响应数据解密");
        }
    }

    private Object encryptTransformedResponse(ApiData targetApiData,
                                              ApplicationData targetApplicationData,
                                              Object transformedResponse) {
        return ApiDataDecryptExecutor.encryptData(
                targetApiData.getIsDecode(),
                targetApplicationData,
                JsonUtils.getJson().toJson(transformedResponse)
        );
    }

    @Override
    public int getOrder() {
        return Integer.MAX_VALUE;
    }
}
