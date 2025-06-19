package org.apollo.data.gateway.infrastructure.framework.filter;

import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.RequestFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequestData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.ServerWebDataExchange;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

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
public class TaskInstanceResponseResolverRequestFilter implements RequestFilter, Ordered {

    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;

    @Override
    public Object filter(ServerWebDataExchange exchange, RequestFilterChain chain) {
        List<TaskResponseData> dataList = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST);
        List<TaskRequestData> targetRequestDataList = exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
        ArgumentAssert.notEmpty(targetRequestDataList, "数据转换任务不能为空");
        List<Object> responseDataList = Lists.newArrayList();
        if (dataList == null) {
            dataList = Lists.newArrayList();
        }
        Map<String, TaskResponseData> responseDataMap = dataList.stream().collect(Collectors.toMap(TaskResponseData::getTaskId, k -> k));
        for (TaskRequestData taskRequestData : Objects.requireNonNull(targetRequestDataList)) {
            TransformTask transformTask = taskRequestData.getTransformTask();
            TaskResponseData taskResponseData = responseDataMap.get(transformTask.getTaskId());
            if (transformTask.getResponseTransform()) {
                Object data = taskResponseData.getData();
                ArgumentAssert.notNull(data, "响应结果丢失,无法进行响应数据映射");
                ApiData apiData = taskRequestData.getApiData();
                List<ApiResponseField> responseSchemaFields = apiData.getResponseSchemaFields();
                DataTransformExecutor dataTransformExecutor = dataTransformExecutorFactory.getExecutor(DataTransformEnum.REQUEST_TRANSFORM.getCode());
                Object responseData = dataTransformExecutor.transformResponse(exchange, taskResponseData, responseSchemaFields);
                if (responseData != null) {
                    responseDataList.add(responseData);
                }
            } else {
                DataTransformExecutor dataTransformExecutor = dataTransformExecutorFactory.getExecutor(DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode());
                Object responseData = dataTransformExecutor.transformResponse(exchange, taskResponseData, null);
                if (responseData != null) {
                    responseDataList.add(responseData);
                }
            }
        }
        return responseDataList;
    }

    @Override
    public int getOrder() {
        return Integer.MIN_VALUE + 7;
    }
}
