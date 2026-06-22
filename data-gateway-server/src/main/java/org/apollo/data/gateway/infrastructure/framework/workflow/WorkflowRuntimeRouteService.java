package org.apollo.data.gateway.infrastructure.framework.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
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
    private final WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private final WorkflowTriggerRepository workflowTriggerRepository;
    private final org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository workflowContextFieldRepository;
    private final WorkflowMetricsService metricsService;

    /**
     * 按模型编码获取模型路由，优先读取缓存；未命中时从库加载并回填缓存。
     * <p>命中路由按 {@link #ROUTE_TTL} 缓存，未匹配路由按 {@link #EMPTY_ROUTE_TTL} 缓存以防穿透。</p>
     *
     * @param modelCode: API 模型编码
     * @return 模型路由；未匹配到启用节点时返回未命中路由对象
     */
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

    /**
     * 按工作流ID获取工作流路由，优先读取缓存；未命中时从库加载并回填缓存。
     * <p>命中路由按 {@link #ROUTE_TTL} 缓存，未匹配路由按 {@link #EMPTY_ROUTE_TTL} 缓存以防空穿透。</p>
     *
     * @param workflowId: 工作流定义ID
     * @return 工作流路由；工作流未启用或缺失时返回未命中路由对象
     */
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

    /**
     * 预热工作流路由：构建工作流路由并其下所有节点的模型路由，批量回填两级缓存。
     * <p>用于工作流发布或缓存清理后主动预热，避免首批请求发生缓存未命中。</p>
     *
     * @param workflowId: 工作流定义ID
     * @return 预热成功的工作流路由
     */
    public WorkflowRuntimeRoute warmUpWorkflowRoute(Long workflowId) {
        WorkflowRuntimeRoute route = loadWorkflowRoute(workflowId);
        ArgumentAssert.isTrue(route.isMatched(), "工作流运行期路由构建失败");
        String tenantId = RequestLocalContextHolder.getTenantId();
        String workflowRouteKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION, tenantId, workflowId);
        cacheService.set(workflowRouteKey, route, ROUTE_TTL);
        route.getNodesByNodeKey().values().forEach(node -> {
            // 合并同 modelCode 的已有候选缓存（其他工作流可能已写入），追加当前候选后写回
            String modelRouteKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL, tenantId, node.getSourceModelCode());
            WorkflowRuntimeModelRoute existing = cacheService.get(modelRouteKey);
            WorkflowTrigger trigger = route.getWorkflowTrigger();
            ModelRouteCandidate newCandidate = new ModelRouteCandidate(
                    workflowId, route.getWorkflowDefinition().getWorkflowKey(), route.getWorkflowDefinition().getVersion(),
                    node.getNodeKey(), node.getNodeType(), node.getSourceModelCode(),
                    trigger != null ? trigger.getBusinessKeyCode() : null,
                    trigger != null ? trigger.getBusinessKeyExpr() : null);
            List<ModelRouteCandidate> merged = new java.util.ArrayList<>();
            if (existing != null && existing.isMatched() && existing.getCandidates() != null) {
                // 去重：避免同一 workflowId + nodeKey 重复
                boolean duplicate = existing.getCandidates().stream()
                        .anyMatch(c -> c.workflowId().equals(workflowId) && c.nodeKey().equals(node.getNodeKey()));
                if (!duplicate) {
                    merged.addAll(existing.getCandidates());
                }
            }
            merged.add(newCandidate);
            WorkflowRuntimeModelRoute modelRoute = new WorkflowRuntimeModelRoute()
                    .setMatched(true)
                    .setCandidates(merged);
            cacheService.set(modelRouteKey, modelRoute, ROUTE_TTL);
        });
        return route;
    }

    /**
     * 清理当前租户的全部工作流路由缓存（模型路由与工作流路由），供工作流配置变更后失效缓存。
     */
    public void clearTenantRouteCache() {
        String tenantId = RequestLocalContextHolder.getTenantId();
        deleteByPattern(StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL_TENANT, tenantId));
        deleteByPattern(StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION_TENANT, tenantId));
    }

    /**
     * 按模型编码从库加载模型路由：查询启用节点并校验所属工作流路由，要求唯一匹配。
     *
     * @param modelCode: API 模型编码
     * @return 命中且唯一时返回模型路由；为空或匹配多个时返回未命中路由对象
     */
    private WorkflowRuntimeModelRoute loadModelRoute(String modelCode) {
        if (modelCode == null || modelCode.isBlank()) {
            return WorkflowRuntimeModelRoute.empty();
        }
        List<WorkflowTaskNode> nodes = workflowTaskNodeRepository.list(new LambdaQueryWrapper<WorkflowTaskNode>()
                .eq(WorkflowTaskNode::getSourceModelCode, modelCode)
                .eq(WorkflowTaskNode::getStatus, Boolean.TRUE));
        if (CollectionUtils.isEmpty(nodes)) {
            return WorkflowRuntimeModelRoute.empty();
        }
        List<ModelRouteCandidate> candidates = nodes.stream()
                .map(node -> {
                    WorkflowRuntimeRoute route = getWorkflowRoute(node.getWorkflowId());
                    if (route == null || !route.isMatched()) {
                        return null;
                    }
                    WorkflowDefinition def = route.getWorkflowDefinition();
                    WorkflowTrigger trigger = route.getWorkflowTrigger();
                    return new ModelRouteCandidate(
                            node.getWorkflowId(),
                            def.getWorkflowKey(), def.getVersion(),
                            node.getNodeKey(), node.getNodeType(), node.getSourceModelCode(),
                            trigger != null ? trigger.getBusinessKeyCode() : null,
                            trigger != null ? trigger.getBusinessKeyExpr() : null);
                })
                .filter(java.util.Objects::nonNull)
                .toList();
        if (candidates.isEmpty()) {
            return WorkflowRuntimeModelRoute.empty();
        }
        return new WorkflowRuntimeModelRoute().setMatched(true).setCandidates(candidates);
    }

    /**
     * 按工作流ID从库加载工作流路由：组装定义、触发规则、节点映射与上下文字段。
     * <p>任一关键配置缺失或未启用时返回未命中路由对象。</p>
     *
     * @param workflowId: 工作流定义ID
     * @return 装配完成的工作流路由；不满足启用条件时返回未命中路由对象
     */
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
        List<WorkflowTaskNode> nodes = workflowTaskNodeRepository.listByWorkflowId(workflowId);
        if (CollectionUtils.isEmpty(nodes)) {
            return WorkflowRuntimeRoute.empty();
        }
        Map<String, WorkflowTaskNode> nodesBySourceModelCode = nodes.stream()
                .collect(Collectors.toMap(WorkflowTaskNode::getSourceModelCode, Function.identity(), (left, right) -> left));
        Map<String, WorkflowTaskNode> nodesByNodeKey = nodes.stream()
                .collect(Collectors.toMap(WorkflowTaskNode::getNodeKey, Function.identity(), (left, right) -> left));
        List<WorkflowContextField> contextFields = workflowContextFieldRepository.listByWorkflowId(workflowId);
        return new WorkflowRuntimeRoute()
                .setMatched(true)
                .setWorkflowDefinition(definition)
                .setWorkflowTrigger(trigger)
                .setNodesBySourceModelCode(nodesBySourceModelCode)
                .setNodesByNodeKey(nodesByNodeKey)
                .setContextFields(contextFields);
    }

    /**
     * 按通配模式删除匹配的全部缓存键。
     *
     * @param pattern: 缓存键匹配模式
     */
    private void deleteByPattern(String pattern) {
        Set<String> keys = cacheService.keys(pattern);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(cacheService::del);
        }
    }
}
