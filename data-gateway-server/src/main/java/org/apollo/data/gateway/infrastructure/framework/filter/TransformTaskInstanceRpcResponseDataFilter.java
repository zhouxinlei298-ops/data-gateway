package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.support.RpcResponseException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据转换任务实例RPC响应数据过滤器，链路中第八个执行的过滤器，负责将处理后的RPC响应数据写入上下文。
 * <p>
 * 本过滤器从批量执行结果（BatchTaskExecutionResult）中提取各任务的执行结果，进行以下处理：
 * <ul>
 *   <li>校验批量执行结果和任务数据是否存在，不存在则抛出异常</li>
 *   <li>遍历每个任务的执行结果，检查是否全部成功；遇到失败任务立即抛出异常终止链路</li>
 *   <li>将成功的任务结果转换为 {@link org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData} 列表</li>
 *   <li>将处理后的响应数据列表存入 ServerApiDataExchange 上下文，供后续响应处理过滤器使用</li>
 * </ul>
 * <p>
 * 设计意图：将RPC响应数据的提取和校验逻辑从响应处理过滤器中前置分离，
 * 确保进入响应处理阶段的都是经过校验的成功数据，简化后续过滤器的职责。
 * 通过 {@link ApiFilterExecutionSupport#runBlocking} 调度到 boundedElastic 线程池执行。
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceRpcResponseDataFilter implements ApiFilter, Ordered {

    /**
     * 执行过滤器核心逻辑：从批量执行结果中提取成功的任务响应数据，校验后写入上下文。
     * <p>
     * 如果任何任务执行失败，将立即抛出 {@link RpcResponseException} 终止链路。
     *
     * @param exchange 服务端API数据交换上下文，包含批量执行结果
     * @param chain    过滤器链，用于继续执行后续过滤器
     * @return {@link Mono}&lt;Object&gt; 异步执行结果，由下游过滤器链决定最终返回值
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 工作流重复触发：跳过响应数据校验，直接放行后续过滤器
        WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (workflowContext != null && workflowContext.isDuplicate()) {
            return chain.filter(exchange);
        }
        return ApiFilterExecutionSupport.runBlocking(() -> {
            // 获取批量执行结果
            BatchTaskExecutionResult batchResult = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR);
            ArgumentAssert.notNull(batchResult, "批量执行结果为空");

            // 检查所有任务是否成功并收集数据
            Map<String, TaskExecutionResult> results = batchResult.results();
            if (MapUtils.isEmpty(results)) {
                throw new RpcResponseException("批量执行结果中没有任务数据");
            }
            // 收集成功任务的数据，同时检查是否有失败任务
            List<TaskResponseData> dataList = results.values().stream()
                    .map(taskResult -> {
                        if (!taskResult.success()) {
                            // 遇到失败任务，立即抛出异常
                            throw new RpcResponseException(taskResult.errorMessage());
                        }
                        // 成功任务且有数据，转换为响应数据
                        TaskResponseData responseData = new TaskResponseData();
                        responseData.setTaskId(taskResult.taskId());
                        responseData.setData(taskResult.data());
                        return responseData;
                    })
                    .collect(Collectors.toList());

            // 将处理后的数据存入上下文
            exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, dataList);
        }).then(Mono.defer(() -> chain.filter(exchange)));
    }

    /**
     * 获取过滤器的执行顺序。
     * <p>
     * 返回 {@link SortedApiEnum#TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER} 对应的排序值，
     * 确保本过滤器在过滤器链中按第八个顺序执行，位于持久化过滤器之后、响应处理过滤器之前。
     *
     * @return 过滤器的排序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_RESPONSE_DATA_FILTER.getOrder();
    }
}
