package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowIdempotentService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeResolveService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTriggerResult;
import org.apollo.data.gateway.infrastructure.support.WorkflowIdempotentException;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

/**
 * 工作流触发解析过滤器。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowTriggerResolveApiFilter implements ApiFilter, Ordered {

    private final WorkflowRuntimeResolveService workflowRuntimeResolveService;
    private final WorkflowIdempotentService workflowIdempotentService;

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.runBlocking(() -> {
                    WorkflowTriggerResult triggerResult = resolveWorkflow(exchange);
                    if (isShortTermLockConflict(triggerResult)) {
                        throw WorkflowIdempotentException.duplicate(triggerResult);
                    }
                })
                .then(Mono.defer(() -> chain.filter(exchange)))
                .onErrorResume(error -> {
                    // 后续链路异常时（如字段映射校验失败），优先释放新创建实例的幂等锁，避免锁残留
                    releaseIdempotentLock(exchange, "ERROR");
                    return Mono.error(error);
                })
                .doFinally(signalType -> {
                    if (signalType != SignalType.ON_ERROR) {
                        releaseIdempotentLock(exchange, signalType.name());
                    }
                });
    }

    /**
     * 是否为短期幂等锁抢占失败。
     * <p>只有并发创建同一工作流实例时需要阻断链路；已存在实例或节点已完成等工作流状态命中，
     * 仍按普通任务链路继续执行。</p>
     *
     * @param triggerResult 工作流触发解析结果
     * @return true 表示 Redis 短期锁冲突，需要直接抛幂等异常
     */
    private boolean isShortTermLockConflict(WorkflowTriggerResult triggerResult) {
        return triggerResult != null
                && triggerResult.decision() != null
                && triggerResult.decision().isBlocking();
    }

    /**
     * 释放幂等锁：仅当本次请求新建了工作流实例且持有幂等锁时才释放。
     *
     * @param exchange: 服务端API数据交换上下文
     */
    private void releaseIdempotentLock(ServerApiDataExchange exchange, String reason) {
        Object raw = exchange.getAttributes().get(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (!(raw instanceof WorkflowRuntimeContext context)) {
            return;
        }
        String redisKey = workflowIdempotentService.releaseHeldLock(context);
        if (redisKey == null) {
            return;
        }
        String workflowKey = context.getWorkflowDefinition() != null
                ? context.getWorkflowDefinition().getWorkflowKey() : "unknown";
        log.warn("已释放工作流幂等锁 reason={}, workflowKey={}, businessKeyValue={}, redisKey={}",
                reason,
                workflowKey,
                context.getBusinessKeyValue(),
                redisKey);
    }

    private WorkflowTriggerResult resolveWorkflow(ServerApiDataExchange exchange) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        WorkflowTriggerResult triggerResult = workflowRuntimeResolveService.resolve(exchange);
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (context != null) {
            String workflowKey = context.getWorkflowDefinition() != null
                    ? context.getWorkflowDefinition().getWorkflowKey() : "unknown";
            log.debug("命中工作流路由，workflowKey={}, nodeKey={}, businessKeyCode={}, businessKeyValue={}, workflowInstanceId={}, routeDecision={}, duplicate={}",
                    workflowKey,
                    context.getCurrentNode() == null ? null : context.getCurrentNode().getNodeKey(),
                    context.getBusinessKeyCode(),
                    context.getBusinessKeyValue(),
                    context.getWorkflowInstanceId(),
                    context.getRouteDecision(),
                    context.isDuplicate());
        }
        return triggerResult;
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.WORKFLOW_TRIGGER_RESOLVE_FILTER.getOrder();
    }
}
