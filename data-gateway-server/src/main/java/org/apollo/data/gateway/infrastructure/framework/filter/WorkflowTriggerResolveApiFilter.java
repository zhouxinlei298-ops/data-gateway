package org.apollo.data.gateway.infrastructure.framework.filter;

import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeResolveService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTriggerResult;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Optional;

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

    @Override
    public Mono<Object> filter(ServerApiDataExchange exchange, ApiFilterChain chain) {
        return ApiFilterExecutionSupport.callBlocking(() -> Optional.ofNullable(resolveWorkflow(exchange)))
                .flatMap(resultOptional -> {
                    if (resultOptional.isPresent()
                            && resultOptional.get() instanceof WorkflowTriggerResult triggerResult
                            && triggerResult.isDuplicate()) {
                        return Mono.just(R.success(triggerResult));
                    }
                    return chain.filter(exchange);
                });
    }

    private Object resolveWorkflow(ServerApiDataExchange exchange) {
        ApplicationAPIData applicationApiData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA);
        ArgumentAssert.notNull(applicationApiData, "API请求上下文数据不能为空");
        WorkflowTriggerResult result = workflowRuntimeResolveService.resolve(exchange);
        WorkflowRuntimeContext context = exchange.getAttribute(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT);
        if (context != null) {
            log.info("命中工作流路由，workflowKey={}, nodeKey={}, businessKeyCode={}, businessKeyValue={}, workflowInstanceId={}",
                    context.getWorkflowDefinition().getWorkflowKey(),
                    context.getCurrentNode() == null ? null : context.getCurrentNode().getNodeKey(),
                    context.getBusinessKeyCode(),
                    context.getBusinessKeyValue(),
                    context.getWorkflowInstanceId());
        }
        return result;
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.WORKFLOW_TRIGGER_RESOLVE_FILTER.getOrder();
    }
}
