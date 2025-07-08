package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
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

import java.util.*;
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
        List<TaskResponseData> dataList = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST);
        List<TaskRequestData> targetRequestDataList = exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        ArgumentAssert.notEmpty(targetRequestDataList, "数据转换任务不能为空");
        // 将响应数据转换为Map以便快速查找
        Map<String, TaskResponseData> responseDataMap = Optional.ofNullable(dataList)
                .orElse(Collections.emptyList())
                .stream()
                .collect(Collectors.toMap(TaskResponseData::getTaskId, k -> k, (existing, replacement) -> existing));
        // 处理每个请求任务对应的响应数据
        return targetRequestDataList.stream()
                .map(taskRequestData -> processTaskResponse(exchange, taskRequestData, responseDataMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 转换任务执行结果响应
     *
     * @param exchange        exchange
     * @param taskRequestData 请求数据
     * @param responseDataMap 响应数据Map
     * @return Object
     */
    private Object processTaskResponse(ServerApiDataExchange exchange,
                                       TaskRequestData taskRequestData,
                                       Map<String, TaskResponseData> responseDataMap) {
        TransformTask transformTask = taskRequestData.getTransformTask();
        TaskResponseData taskResponseData = responseDataMap.get(transformTask.getTaskId());

        // 检查响应数据是否存在
        ArgumentAssert.isFalse(taskResponseData == null || taskResponseData.getData() == null, "响应结果丢失,无法进行响应数据映射. TaskId: {}", transformTask.getTaskId());

        // 获取执行器
        String executorCode = transformTask.getResponseTransform()
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();

        DataTransformExecutor executor = dataTransformExecutorFactory.getExecutor(executorCode);

        // 执行响应转换
        Object transformResponse;
        if (transformTask.getResponseTransform()) {
            // 执行响应数据解密
            ApiData targetApiData = taskRequestData.getTargetApiData();
            if (ObjectUtils.isNotEmpty(taskResponseData.getData()) && taskResponseData.getData() instanceof String) {
                String decryptedRequestBody = ApiDataDecryptExecutor.decryptData(targetApiData.getIsDecode(), taskRequestData.getTargetApplicationData(), Convert.toStr(taskResponseData.getData()));
                taskResponseData.setData(decryptedRequestBody);
            } else {
                log.error("暂不支持其他类型的响应数据解密");
            }
            List<ApiResponseField> responseSchemaFields = targetApiData.getResponseFields();
            ArgumentAssert.notNull(responseSchemaFields, "响应体结构字段集合配置为空");
            transformResponse = executor.transformResponse(exchange, taskResponseData, responseSchemaFields);
            if (ObjectUtils.isEmpty(transformResponse)) {
                return null;
            }
            return ApiDataDecryptExecutor.encryptData(
                    targetApiData.getIsDecode(),
                    taskRequestData.getTargetApplicationData(),
                    JsonUtils.getJson().toJson(transformResponse));
        } else {
            return executor.transformResponse(exchange, taskResponseData, null);
        }
    }

    @Override
    public int getOrder() {
        return Integer.MAX_VALUE;
    }
}
