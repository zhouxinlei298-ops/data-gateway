package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ReactorRequestContextHolder;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.service.BatchTaskExecutionService;
import org.apollo.data.gateway.infrastructure.framework.service.TransformTaskDailyStatsAsyncService;
import org.apollo.data.gateway.infrastructure.framework.utils.ServerRequestUtils;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Objects;

/**
 * 数据转换任务实例RPC请求过滤器，链路中第六个执行的过滤器，负责并行执行RPC请求到目标应用。
 * <p>
 * 本过滤器作为薄编排器（Thin Orchestrator），不直接执行RPC调用，而是委托
 * {@link org.apollo.data.gateway.infrastructure.framework.service.BatchTaskExecutionService}
 * 对上下文中的任务实例列表进行并行RPC请求调度。执行完成后：
 * <ul>
 *   <li>将批量执行结果（BatchTaskExecutionResult）存入上下文，供后续持久化和响应处理过滤器使用</li>
 *   <li>将任务日志列表存入上下文，供持久化过滤器异步写入</li>
 *   <li>通过 {@link org.apollo.data.gateway.infrastructure.framework.service.TransformTaskDailyStatsAsyncService} 异步记录每日统计信息</li>
 * </ul>
 * <p>
 * 设计意图：将RPC执行与任务实例创建、持久化、响应处理解耦，通过过滤器链顺序编排实现职责单一化。
 * 本过滤器运行在 Reactor 线程上，所有RPC调用均为非阻塞式。
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:46:18
 */
@Slf4j
@Component
public class TransformTaskInstanceRpcApiFilter implements ApiFilter, Ordered {

    @Autowired
    private BatchTaskExecutionService batchTaskExecutionService;
    @Autowired
    private TransformTaskDailyStatsAsyncService dailyStatsAsyncService;

    /**
     * 执行过滤器核心逻辑：从上下文中获取任务实例列表，并行发起RPC请求到目标应用，
     * 并将执行结果和任务日志存入上下文，然后异步记录每日统计信息。
     *
     * @param exchange 服务端API数据交换上下文，包含任务实例列表和目标请求数据列表
     * @param chain    过滤器链，用于继续执行后续过滤器
     * @return {@link Mono}&lt;Object&gt; 异步执行结果，由下游过滤器链决定最终返回值
     */
    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        // 工作流重复触发：跳过RPC执行，直接放行后续过滤器
        WorkflowRuntimeContext workflowContext = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (workflowContext != null && workflowContext.isDuplicate()) {
            return chain.filter(exchange);
        }
        String clientIp = ServerRequestUtils.getClientIp(exchange.getRequest());
        List<TransformTaskInstanceDocument> taskInstances = exchange.getAttribute(
                GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST);
        ArgumentAssert.notEmpty(taskInstances, "任务实例不能为空");

        return batchTaskExecutionService.executeBatch(taskInstances, clientIp)
                .doOnNext(batchResult -> {
                    Objects.requireNonNull(batchResult, "批量任务执行服务结果为空");
                    exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR, batchResult);
                    exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST, batchResult.taskLogs());
                })
                .flatMap(batchResult -> Mono.deferContextual(contextView -> {
                    String tenantId = ReactorRequestContextHolder.getTenantId(contextView);
                    List<TaskRpcInvocation> taskRpcInvocationList = exchange.getAttribute(
                            GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST);
                    ArgumentAssert.notEmpty(taskRpcInvocationList, "目标请求数据不能为空");
                    dailyStatsAsyncService.recordStatsAsync(tenantId, taskRpcInvocationList, batchResult);
                    return chain.filter(exchange);
                }));
    }

    /**
     * 获取过滤器的执行顺序。
     * <p>
     * 返回 {@link SortedApiEnum#TRANSFORM_TASK_INSTANCE_RPC_FILTER} 对应的排序值，
     * 确保本过滤器在过滤器链中按第六个顺序执行。
     *
     * @return 过滤器的排序值
     */
    @Override
    public int getOrder() {
        return SortedApiEnum.TRANSFORM_TASK_INSTANCE_RPC_FILTER.getOrder();
    }
}
