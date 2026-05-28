package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ResponseFieldData;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * description: 数据转换任务实例响应转换过滤器
 * 责任：处理API响应数据的转换、解密和加密逻辑
 * <p>
 * 执行顺序：Integer.MAX_VALUE（最后一个执行，作为责任链的终端）
 *
 * @author zhouxinlei
 * @since 2025-07-13 17:33:28
 */
@Component
@Slf4j
public class TransformTaskInstanceRpcResponseHandleApiFilter implements ApiFilter, Ordered {

    @Autowired
    private DataTransformExecutorFactory dataTransformExecutorFactory;
    @Autowired
    private ApiDataDecryptExecutor apiDataDecryptExecutor;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.callBlocking(() -> {
            // 从上下文获取响应数据和请求数据
            List<TaskResponseData> responses = getResponseDataList(exchange);
            List<TaskRequest> requests = getRequestDataList(exchange);

            ArgumentAssert.notEmpty(responses, "任务响应数据不能为空");
            ArgumentAssert.notEmpty(requests, "数据转换任务不能为空");

            // 构建响应数据Map（按taskId索引），便于快速查找
            Map<String, TaskResponseData> responseMap = mapResponseDataById(responses);

            // 处理每个任务的响应转换。外层 callBlocking 已经负责阻塞边界和上下文恢复。
            return requests.stream()
                    .map(request -> processTask(exchange, request, responseMap))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        });
    }

    /**
     * 从上下文获取响应数据列表
     *
     * @param exchange 请求上下文
     * @return 响应数据列表
     */
    private List<TaskResponseData> getResponseDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST);
    }

    /**
     * 从上下文获取请求数据列表
     *
     * @param exchange 请求上下文
     * @return 请求数据列表
     */
    private List<TaskRequest> getRequestDataList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST);
    }

    /**
     * 将响应数据列表转换为按taskId索引的Map
     *
     * @param responses 响应数据列表
     * @return taskId -> TaskResponseData 的映射
     */
    private Map<String, TaskResponseData> mapResponseDataById(List<TaskResponseData> responses) {
        if (responses == null) {
            return Collections.emptyMap();
        }
        return responses.stream()
                .collect(Collectors.toMap(TaskResponseData::getTaskId, task -> task, (old, neu) -> old));
    }

    /**
     * 处理单个任务的响应转换
     *
     * @param exchange    请求上下文
     * @param request     任务请求数据
     * @param responseMap 响应数据Map（按taskId索引）
     * @return 转换后的响应数据，如果响应数据为空则返回null
     */
    private Object processTask(ServerApiDataExchange exchange,
                               TaskRequest request,
                               Map<String, TaskResponseData> responseMap) {
        TransformTask task = request.getTransformTask();
        TaskResponseData response = responseMap.get(task.getTaskId());

        ArgumentAssert.notNull(response, "任务响应数据丢失,无法进行响应数据映射. TaskId: {}", task.getTaskId());
        if (ObjectUtils.isEmpty(response.getData())) {
            return null;
        }

        DataTransformExecutor executor = dataTransformExecutorFactory.getResponseExecutor(task);

        // 根据是否需要字段映射转换，选择不同的处理路径
        if (task.getResponseTransform()) {
            return processTransformedResponse(exchange, request, response, executor);
        } else {
            Object transformed = executor.transformResponse(exchange, response, null);
            return buildFinalResponse(request, transformed);
        }
    }

    /**
     * 处理需要字段映射转换的响应数据
     * <p>
     * 流程：解密（如果需要） -> 字段映射转换 -> 加密（如果需要）
     *
     * @param exchange 请求上下文
     * @param request  任务请求数据
     * @param response 任务响应数据
     * @param executor 数据转换执行器
     * @return 转换并加密后的响应数据
     */
    private Object processTransformedResponse(ServerApiDataExchange exchange,
                                              TaskRequest request,
                                              TaskResponseData response,
                                              DataTransformExecutor executor) {
        ApiData targetApiData = request.getTargetApiData();

        // 步骤1: 如果响应是加密的，先解密（使用副本，不修改原始对象）
        TaskResponseData responseData = response;
        if (targetApiData.getResponseIsEncrypted()) {
            responseData = decryptResponseData(request, response);
        }

        // 步骤2: 执行字段映射转换
        List<ResponseFieldData> responseFields = targetApiData.getResponseFields();
        ArgumentAssert.notNull(responseFields, "响应体结构字段集合配置为空");

        Object transformed = executor.transformResponse(exchange, responseData, responseFields);
        if (ObjectUtils.isEmpty(transformed)) {
            return null;
        }

        // 步骤3: 根据配置决定是否重新加密
        if (request.getTransformTask().getResponseShouldReEncrypt()) {
            return apiDataDecryptExecutor.encryptData(
                    request.getTargetApplicationData(),
                    transformed);
        } else {
            // 不需要加密，则返回转换后的数据
            return transformed;
        }
    }

    /**
     * 解密响应数据，返回解密后的副本，不修改原始对象
     *
     * @param request  任务请求数据
     * @param response 任务响应数据
     * @return 解密后的 TaskResponseData 副本
     */
    private TaskResponseData decryptResponseData(TaskRequest request, TaskResponseData response) {
        Object data = response.getData();
        if (data instanceof String) {
            String decrypted = apiDataDecryptExecutor.decryptData(
                    true,
                    request.getTargetApplicationData(),
                    Convert.toStr(data)
            );
            TaskResponseData decryptedResponse = new TaskResponseData();
            decryptedResponse.setTaskId(response.getTaskId());
            decryptedResponse.setData(decrypted);
            return decryptedResponse;
        } else {
            throw new IllegalArgumentException("暂不支持非字符串类型的响应数据解密，数据类型: " + data.getClass().getName());
        }
    }

    /**
     * 构建最终响应
     * <p>
     * 根据原始响应是否加密和是否需要重新加密，决定返回格式：
     * <ul>
     *   <li>原始响应已加密 -> 直接返回密文</li>
     *   <li>原始响应未加密 + 需要重新加密 -> 加密后返回</li>
     *   <li>原始响应未加密 + 不需要重新加密 -> 直接返回明文</li>
     * </ul>
     *
     * @param request             任务请求数据
     * @param transformedResponse 转换后的响应数据
     * @return 最终响应数据（可能是明文或密文）
     */
    private Object buildFinalResponse(TaskRequest request, Object transformedResponse) {
        ApiData targetApiData = request.getTargetApiData();
        TransformTask task = request.getTransformTask();

        // 场景1: 原始响应是加密的 -> 直接返回密文
        if (targetApiData.getResponseIsEncrypted()) {
            ArgumentAssert.isTrue(transformedResponse instanceof String, "响应数据不是密文，请检查配置是否正确");
            return transformedResponse;
        }

        // 场景2: 原始响应未加密的情况
        if (task.getResponseShouldReEncrypt()) {
            // 需要重新加密
            return apiDataDecryptExecutor.encryptData(request.getTargetApplicationData(), transformedResponse);
        }
        // 不需要加密，直接返回明文
        return transformedResponse;
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_HANDLE_FILTER.getOrder();
    }
}
