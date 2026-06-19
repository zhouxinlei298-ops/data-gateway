package org.apollo.data.gateway.infrastructure.framework.filter;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowExpressionExtractor;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowIdempotentService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTriggerResult;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowExpressionExtractor expressionExtractor;
    private final WorkflowIdempotentService idempotentService;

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
        RequestDataParam requestDataParam = exchange.getRequestDataParam();
        String appId = applicationApiData.getApplicationData().getAppId();
        String modelCode = requestDataParam.getCode();
        List<WorkflowTrigger> triggers = workflowTriggerRepository.listByApiModel(appId, modelCode);
        if (CollectionUtils.isEmpty(triggers)) {
            return null;
        }
        Map<String, Object> schemaBody = getSchemaBody(exchange);
        for (WorkflowTrigger trigger : triggers) {
            WorkflowRuntimeContext context = tryBuildContext(trigger, schemaBody);
            if (context != null) {
                exchange.getAttributes().put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, context);
                log.info("命中工作流触发规则，workflowKey={}, businessKeyCode={}, businessKeyValue={}, workflowInstanceId={}",
                        context.getWorkflowDefinition().getWorkflowKey(),
                        context.getBusinessKeyCode(),
                        context.getBusinessKeyValue(),
                        context.getWorkflowInstanceId());
                if (!context.isNewInstance()) {
                    return new WorkflowTriggerResult(
                            context.getWorkflowInstanceId(),
                            context.getBusinessKeyCode(),
                            context.getBusinessKeyValue(),
                            context.getBusinessObjectName(),
                            "DUPLICATE",
                            true);
                }
                return null;
            }
        }
        return null;
    }

    private WorkflowRuntimeContext tryBuildContext(WorkflowTrigger trigger, Map<String, Object> schemaBody) {
        WorkflowDefinition definition = workflowDefinitionRepository.getById(trigger.getWorkflowId());
        if (definition == null || !Boolean.TRUE.equals(definition.getStatus())) {
            return null;
        }
        WorkflowNode triggerNode = workflowNodeRepository.getByWorkflowIdAndNodeKey(
                definition.getId(), trigger.getTriggerNodeKey());
        if (triggerNode == null || StringUtils.isBlank(triggerNode.getTaskId())) {
            return null;
        }
        String businessKeyValue = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessKeyExpr());
        if (StringUtils.isBlank(businessKeyValue)) {
            return null;
        }
        String workflowInstanceId = String.valueOf(IdUtil.getSnowflakeNextId());
        String businessObjectName = expressionExtractor.extractAsString(schemaBody, trigger.getBusinessNameExpr());
        Map<String, Object> contextData = extractContextData(definition.getId(), schemaBody);
        WorkflowIdempotentService.WorkflowIdempotentResult idem = idempotentService.tryAcquire(
                RequestLocalContextHolder.getTenantId(),
                definition.getWorkflowKey(),
                definition.getVersion(),
                trigger.getBusinessKeyCode(),
                businessKeyValue,
                workflowInstanceId,
                businessObjectName);
        String effectiveWorkflowInstanceId = StringUtils.defaultIfBlank(idem.workflowInstanceId(), workflowInstanceId);
        return new WorkflowRuntimeContext()
                .setWorkflowInstanceId(effectiveWorkflowInstanceId)
                .setNewInstance(idem.acquired())
                .setIdempotentRedisKey(idem.redisKey())
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setTriggerNode(triggerNode)
                .setBusinessKeyCode(trigger.getBusinessKeyCode())
                .setBusinessKeyName(trigger.getBusinessKeyName())
                .setBusinessKeyValue(businessKeyValue)
                .setBusinessObjectName(businessObjectName)
                .setContextData(contextData);
    }

    private Map<String, Object> extractContextData(Long workflowId, Map<String, Object> schemaBody) {
        Map<String, Object> contextData = new LinkedHashMap<>();
        List<WorkflowContextField> fields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        if (CollectionUtils.isEmpty(fields)) {
            return contextData;
        }
        for (WorkflowContextField field : fields) {
            Object value = expressionExtractor.extract(schemaBody, field.getSourceExpr());
            if (value == null && StringUtils.isNotBlank(field.getDefaultValue())) {
                value = field.getDefaultValue();
            }
            if (value != null) {
                contextData.put(field.getFieldKey(), value);
            }
        }
        return contextData;
    }

    private Map<String, Object> getSchemaBody(ServerApiDataExchange exchange) {
        RequestBodyData bodyData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        return RequestBodyDataResolver.convertBodyToMap(bodyData);
    }

    @Override
    public int getOrder() {
        return SortedApiEnum.WORKFLOW_TRIGGER_RESOLVE_FILTER.getOrder();
    }
}
