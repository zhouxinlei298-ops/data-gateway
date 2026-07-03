package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.convert.Convert;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.decrypt.ApiDataDecryptExecutor;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ResponseFieldData;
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
 * 数据转换任务实例RPC响应处理过滤器，链路中最后执行的过滤器，负责处理API响应数据的转换、解密和加密逻辑。
 * <p>
 * 本过滤器是 ApiFilterChain 中数据转换阶段的终端节点，主要完成以下职责：
 * <ul>
 *   <li>从上下文中获取RPC响应数据列表和任务请求数据列表，按taskId进行匹配</li>
 *   <li>对每个任务的响应数据执行字段映射转换（如配置了 responseTransform）</li>
 *   <li>处理响应数据的解密逻辑：当目标API响应为加密数据时，先解密再进行字段映射</li>
 *   <li>处理响应数据的加密逻辑：当配置了 responseShouldReEncrypt 时，将转换后的数据重新加密</li>
 *   <li>不调用 chain.filter()，直接返回转换后的响应数据列表，作为过滤器链的终止节点</li>
 * </ul>
 * <p>
 * 设计意图：作为过滤器链的终端节点，集中处理所有与响应数据相关的转换和安全操作。
 * 通过 {@link ApiFilterExecutionSupport#callBlocking} 调度到 boundedElastic 线程池执行，
 * 确保解密、加密和字段映射等 CPU 密集型操作不阻塞 Netty EventLoop 线程。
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
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    /**
     * 执行过滤器核心逻辑：从上下文中获取响应数据和请求数据，对每个任务的响应执行转换、解密和加密处理，
     * 直接返回转换后的结果列表，不再调用下游过滤器链。
     *
     * @param exchange 服务端API数据交换上下文，包含响应数据列表和请求数据列表
     * @param chain    过滤器链（本过滤器为终端节点，不会调用 chain.filter）
     * @return {@link Mono}&lt;Object&gt; 异步执行结果，包含转换后的响应数据列表
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.callBlocking(() -> {
            // 从上下文获取响应数据和请求数据
            List<TaskResponseData> responses = getResponseDataList(exchange);
            List<TaskRpcInvocation> taskRpcInvocationList = getInvocationList(exchange);

            ArgumentAssert.notEmpty(responses, "任务响应数据不能为空");
            ArgumentAssert.notEmpty(taskRpcInvocationList, "数据转换任务不能为空");

            // 构建响应数据Map（按taskId索引），便于快速查找
            Map<String, TaskResponseData> responseMap = mapResponseDataById(responses);

            // 处理每个任务的响应转换。外层 callBlocking 已经负责阻塞边界和上下文恢复。
            return taskRpcInvocationList.stream()
                    .map(invocation -> processTaskRpcInvocation(exchange, invocation, responseMap))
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
     * 从上下文获取任务 RPC 调用上下文列表
     *
     * @param exchange 请求上下文
     * @return 任务 RPC 调用上下文列表
     */
    private List<TaskRpcInvocation> getInvocationList(ServerApiDataExchange exchange) {
        return exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST);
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
     * @param invocation  任务RPC调用上下文
     * @param responseMap 响应数据Map（按taskId索引）
     * @return 转换后的响应数据，如果响应数据为空则返回null
     */
    private Object processTaskRpcInvocation(ServerApiDataExchange exchange,
                                            TaskRpcInvocation invocation,
                                            Map<String, TaskResponseData> responseMap) {
        TransformTask task = invocation.getTransformTask();
        TaskResponseData response = responseMap.get(task.getTaskId());

        ArgumentAssert.notNull(response, "任务响应数据丢失,无法进行响应数据映射. TaskId: {}", task.getTaskId());
        if (ObjectUtils.isEmpty(response.getData())) {
            return null;
        }

        DataTransformExecutor executor = dataTransformExecutorFactory.getResponseExecutor(task);
        ApiData targetApiData = invocation.getTargetApiData();
        boolean shouldPrepareResponseData = task.getResponseTransform()
                || StringUtils.isNotBlank(targetApiData.getResponseDataSchema());
        TaskResponseData responseData = shouldPrepareResponseData
                ? prepareResponseData(invocation, response)
                : response;

        // 根据是否需要字段映射转换，选择不同的处理路径
        if (task.getResponseTransform()) {
            return processTransformedResponse(exchange, invocation, responseData, executor);
        } else {
            Object transformed = executor.transformResponse(exchange, task, responseData, null);
            return shouldPrepareResponseData
                    ? buildPreparedFinalResponse(invocation, transformed)
                    : buildFinalResponse(invocation, transformed);
        }
    }

    /**
     * 处理需要字段映射转换的响应数据
     * <p>
     * 流程：解密（如果需要） -> 字段映射转换 -> 加密（如果需要）
     *
     * @param exchange   请求上下文
     * @param invocation 任务RPC调用上下文
     * @param response   任务响应数据
     * @param executor   数据转换执行器
     * @return 转换并加密后的响应数据
     */
    private Object processTransformedResponse(ServerApiDataExchange exchange,
                                              TaskRpcInvocation invocation,
                                              TaskResponseData response,
                                              DataTransformExecutor executor) {
        ApiData targetApiData = invocation.getTargetApiData();

        // 步骤1: 执行字段映射转换
        List<ResponseFieldData> responseFields = targetApiData.getResponseFields();
        ArgumentAssert.notNull(responseFields, "响应体结构字段集合配置为空");

        Object transformed = executor.transformResponse(exchange, invocation.getTransformTask(), response, responseFields);
        if (ObjectUtils.isEmpty(transformed)) {
            return null;
        }

        // 步骤2: 根据配置决定是否重新加密
        if (invocation.getTransformTask().getResponseShouldReEncrypt()) {
            return apiDataDecryptExecutor.encryptData(
                    invocation.getTargetApplicationData(),
                    transformed);
        } else {
            // 不需要加密，则返回转换后的数据
            return transformed;
        }
    }

    private TaskResponseData prepareResponseData(TaskRpcInvocation invocation, TaskResponseData response) {
        ApiData targetApiData = invocation.getTargetApiData();
        TaskResponseData responseData = response;
        if (targetApiData.getResponseIsEncrypted()) {
            responseData = decryptResponseData(invocation, response);
        }
        String responseDataSchema = targetApiData.getResponseDataSchema();
        if (StringUtils.isBlank(responseDataSchema)) {
            return responseData;
        }
        RequestBodyData parsed = dataSchemaDefinitionResolver.resolveBusinessResponseData(
                responseDataSchema,
                responseData.getData());
        TaskResponseData parsedResponse = new TaskResponseData();
        parsedResponse.setTaskId(responseData.getTaskId());
        parsedResponse.setData(parsed.getBody());
        return parsedResponse;
    }

    /**
     * 解密响应数据，返回解密后的副本，不修改原始对象
     *
     * @param invocation 任务RPC调用上下文
     * @param response   任务响应数据
     * @return 解密后的 TaskResponseData 副本
     */
    private TaskResponseData decryptResponseData(TaskRpcInvocation invocation, TaskResponseData response) {
        Object data = response.getData();
        if (data instanceof String) {
            String decrypted = apiDataDecryptExecutor.decryptData(
                    true,
                    invocation.getTargetApplicationData(),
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
     * @param invocation          任务RPC调用上下文
     * @param transformedResponse 转换后的响应数据
     * @return 最终响应数据（可能是明文或密文）
     */
    private Object buildFinalResponse(TaskRpcInvocation invocation, Object transformedResponse) {
        ApiData targetApiData = invocation.getTargetApiData();
        TransformTask task = invocation.getTransformTask();

        // 场景1: 原始响应是加密的 -> 直接返回密文
        if (targetApiData.getResponseIsEncrypted()) {
            ArgumentAssert.isTrue(transformedResponse instanceof String, "响应数据不是密文，请检查配置是否正确");
            return transformedResponse;
        }

        // 场景2: 原始响应未加密的情况
        if (task.getResponseShouldReEncrypt()) {
            // 需要重新加密
            return apiDataDecryptExecutor.encryptData(invocation.getTargetApplicationData(), transformedResponse);
        }
        // 不需要加密，直接返回明文
        return transformedResponse;
    }

    private Object buildPreparedFinalResponse(TaskRpcInvocation invocation, Object transformedResponse) {
        if (invocation.getTransformTask().getResponseShouldReEncrypt()) {
            return apiDataDecryptExecutor.encryptData(invocation.getTargetApplicationData(), transformedResponse);
        }
        return transformedResponse;
    }

    /**
     * 获取过滤器的执行顺序。
     * <p>
     * 返回 {@link SortedApiEnum#TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_HANDLE_FILTER} 对应的排序值，
     * 确保本过滤器作为过滤器链中最后执行的终端节点。
     *
     * @return 过滤器的排序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_HANDLE_FILTER.getOrder();
    }
}
