package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 工作流运行期路由缓存服务。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Service
@RequiredArgsConstructor
public class WorkflowRuntimeRouteService {

    private static final Duration ROUTE_TTL = Duration.ofHours(12);
    private static final Duration EMPTY_ROUTE_TTL = Duration.ofSeconds(60);

    private final CacheService cacheService;
    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowNodeRepository workflowNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowMetricsService metricsService;

    public WorkflowRuntimeModelRoute getModelRoute(String modelCode) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL, tenantId, modelCode);
        WorkflowRuntimeModelRoute cached = cacheService.get(cacheKey);
        if (cached != null) {
            metricsService.recordRouteCache("model", cached.isMatched() ? "hit" : "empty");
            return cached;
        }
        metricsService.recordRouteCache("model", "miss");
        WorkflowRuntimeModelRoute route = loadModelRoute(modelCode);
        cacheService.set(cacheKey, route, route.isMatched() ? ROUTE_TTL : EMPTY_ROUTE_TTL);
        return route;
    }

    public WorkflowRuntimeRoute getWorkflowRoute(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION, tenantId, workflowId);
        WorkflowRuntimeRoute cached = cacheService.get(cacheKey);
        if (cached != null) {
            metricsService.recordRouteCache("workflow", cached.isMatched() ? "hit" : "empty");
            return cached;
        }
        metricsService.recordRouteCache("workflow", "miss");
        WorkflowRuntimeRoute route = loadWorkflowRoute(workflowId);
        cacheService.set(cacheKey, route, route.isMatched() ? ROUTE_TTL : EMPTY_ROUTE_TTL);
        return route;
    }

    public WorkflowRuntimeRoute warmUpWorkflowRoute(Long workflowId) {
        WorkflowRuntimeRoute route = loadWorkflowRoute(workflowId);
        ArgumentAssert.isTrue(route.isMatched(), "工作流运行期路由构建失败");
        String tenantId = RequestLocalContextHolder.getTenantId();
        String workflowRouteKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION, tenantId, workflowId);
        cacheService.set(workflowRouteKey, route, ROUTE_TTL);
        route.getNodesByNodeKey().values().forEach(node -> {
            WorkflowRuntimeModelRoute modelRoute = new WorkflowRuntimeModelRoute()
                    .setMatched(true)
                    .setWorkflowId(workflowId)
                    .setNodeKey(node.getNodeKey())
                    .setNodeType(node.getNodeType())
                    .setSourceModelCode(node.getSourceModelCode());
            String modelRouteKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL, tenantId, node.getSourceModelCode());
            cacheService.set(modelRouteKey, modelRoute, ROUTE_TTL);
        });
        return route;
    }

    public void clearTenantRouteCache() {
        String tenantId = RequestLocalContextHolder.getTenantId();
        deleteByPattern(StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL_TENANT, tenantId));
        deleteByPattern(StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION_TENANT, tenantId));
    }

    private WorkflowRuntimeModelRoute loadModelRoute(String modelCode) {
        if (modelCode == null || modelCode.isBlank()) {
            return WorkflowRuntimeModelRoute.empty();
        }
        List<WorkflowNode> nodes = workflowNodeRepository.list(new LambdaQueryWrapper<WorkflowNode>()
                .eq(WorkflowNode::getSourceModelCode, modelCode)
                .eq(WorkflowNode::getStatus, Boolean.TRUE));
        if (CollectionUtils.isEmpty(nodes)) {
            return WorkflowRuntimeModelRoute.empty();
        }
        List<WorkflowNode> validNodes = nodes.stream()
                .filter(node -> {
                    WorkflowRuntimeRoute route = getWorkflowRoute(node.getWorkflowId());
                    return route != null && route.isMatched();
                })
                .toList();
        if (CollectionUtils.isEmpty(validNodes)) {
            return WorkflowRuntimeModelRoute.empty();
        }
        ArgumentAssert.isTrue(validNodes.size() == 1, "当前API模型匹配到多个启用工作流节点，请检查工作流路由配置");
        WorkflowNode node = validNodes.getFirst();
        return new WorkflowRuntimeModelRoute()
                .setMatched(true)
                .setWorkflowId(node.getWorkflowId())
                .setNodeKey(node.getNodeKey())
                .setNodeType(node.getNodeType())
                .setSourceModelCode(node.getSourceModelCode());
    }

    private WorkflowRuntimeRoute loadWorkflowRoute(Long workflowId) {
        if (workflowId == null) {
            return WorkflowRuntimeRoute.empty();
        }
        WorkflowDefinition definition = workflowDefinitionRepository.getById(workflowId);
        if (definition == null || !Boolean.TRUE.equals(definition.getStatus())) {
            return WorkflowRuntimeRoute.empty();
        }
        WorkflowTrigger trigger = workflowTriggerRepository.getByWorkflowId(workflowId);
        if (trigger == null || !Boolean.TRUE.equals(trigger.getStatus())) {
            return WorkflowRuntimeRoute.empty();
        }
        List<WorkflowNode> nodes = workflowNodeRepository.listByWorkflowId(workflowId);
        if (CollectionUtils.isEmpty(nodes)) {
            return WorkflowRuntimeRoute.empty();
        }
        Map<String, WorkflowNode> nodesBySourceModelCode = nodes.stream()
                .collect(Collectors.toMap(WorkflowNode::getSourceModelCode, Function.identity(), (left, right) -> left));
        Map<String, WorkflowNode> nodesByNodeKey = nodes.stream()
                .collect(Collectors.toMap(WorkflowNode::getNodeKey, Function.identity(), (left, right) -> left));
        List<WorkflowContextField> contextFields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        return new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(nodesBySourceModelCode)
                .setNodesByNodeKey(nodesByNodeKey)
                .setContextFields(contextFields);
    }

    private void deleteByPattern(String pattern) {
        Set<String> keys = cacheService.keys(pattern);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(cacheService::del);
        }
    }
}
