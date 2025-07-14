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

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例响应映射请求过滤器
 * 负责处理API响应数据的转换、解密和加密逻辑
 *
 * @author zhouxinlei
 * @since 2025-07-13 17:33:28
 */
@Component
@Slf4j
public class TaskInstanceTransformResponseApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;

    @Override
    public Object filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        List<TaskResponseData> responses = getResponseDataList(exchange);
        List<TaskRequestData> requests = getRequestDataList(exchange);

        ArgumentAssert.notEmpty(requests, "数据转换任务不能为空");

        Map<String, TaskResponseData> responseMap = mapResponseDataById(responses);

        return requests.stream()
                .map(request -> processTask(exchange, request, responseMap))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<TaskResponseData> getResponseDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST);
    }

    private List<TaskRequestData> getRequestDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
    }

    private Map<String, TaskResponseData> mapResponseDataById(List<TaskResponseData> responses) {
        if (responses == null) {
            return Collections.emptyMap();
        }
        return responses.stream()
                .collect(Collectors.toMap(TaskResponseData::getTaskId, task -> task, (old, neu) -> old));
    }

    private Object processTask(ServerApiDataExchange exchange,
                               TaskRequestData request,
                               Map<String, TaskResponseData> responseMap) {
        TransformTask task = request.getTransformTask();
        TaskResponseData response = responseMap.get(task.getTaskId());

        ArgumentAssert.notNull(response, "任务响应数据丢失,无法进行响应数据映射. TaskId: {}", task.getTaskId());
        if (ObjectUtils.isEmpty(response.getData())) {
            return null;
        }

        DataTransformExecutor executor = getDataTransformExecutor(task);

        // 处理响应数据转换逻辑
        if (task.getResponseTransform()) {
            return processTransformedResponse(exchange, request, response, executor);
        } else {
            Object transformed = executor.transformResponse(exchange, response, null);
            return buildFinalResponse(request, transformed);
        }
    }

    private DataTransformExecutor getDataTransformExecutor(TransformTask task) {
        String executorCode = task.getResponseTransform()
                ? DataTransformEnum.REQUEST_TRANSFORM.getCode()
                : DataTransformEnum.DEFAULT_NO_TRANSFORM.getCode();
        return dataTransformExecutorFactory.getExecutor(executorCode);
    }

    /**
     * 处理响应结果数据
     *
     * @param exchange exchange
     * @param request  任务请求数据
     * @param response 任务结果数据
     * @param executor 数据转换执行器
     * @return Object
     */
    private Object processTransformedResponse(ServerApiDataExchange exchange,
                                              TaskRequestData request,
                                              TaskResponseData response,
                                              DataTransformExecutor executor) {
        ApiData targetApiData = request.getTargetApiData();

        // 如果响应是加密的，先解密再转换
        if (targetApiData.getResponseIsEncrypted()) {
            decryptResponseData(request, response);
        }

        List<ApiResponseField> responseFields = targetApiData.getResponseFields();
        ArgumentAssert.notNull(responseFields, "响应体结构字段集合配置为空");

        // 执行数据转换
        Object transformed = executor.transformResponse(exchange, response, responseFields);
        if (ObjectUtils.isEmpty(transformed)) {
            return null;
        }

        // 根据配置决定是否重新加密
        if (request.getTransformTask().getResponseShouldReEncrypt()) {
            return ApiDataDecryptExecutor.encryptData(
                    request.getTargetApplicationData(),
                    JsonUtils.getJson().toJson(transformed));
        } else {
            // 不需要加密，则返回转换后的数据
            return transformed;
        }
    }

    private void decryptResponseData(TaskRequestData request, TaskResponseData response) {
        Object data = response.getData();
        if (data instanceof String) {
            String decrypted = ApiDataDecryptExecutor.decryptData(
                    true,
                    request.getTargetApplicationData(),
                    Convert.toStr(data)
            );
            response.setData(decrypted);
        } else {
            log.error("暂不支持其他类型的响应数据解密，数据类型: {}", data.getClass().getName());
        }
    }

    private Object buildFinalResponse(TaskRequestData request, Object transformedResponse) {
        ApiData targetApiData = request.getTargetApiData();
        TransformTask task = request.getTransformTask();
        if (targetApiData.getResponseIsEncrypted()) {
            ArgumentAssert.isTrue(transformedResponse instanceof String, "响应数据不是密文，请检查配置是否正确");
            return transformedResponse;
        } else {
            // 判断是否需要重新加密，如果需要，则执行加密并返回新的密文,如果不需要，则返回原始对象
            if (task.getResponseShouldReEncrypt()) {
                return ApiDataDecryptExecutor.encryptData(request.getTargetApplicationData(),
                        JsonUtils.getJson().toJson(transformedResponse));
            } else {
                return transformedResponse;
            }
        }
    }

    @Override
    public int getOrder() {
        return Integer.MAX_VALUE;
    }
}
