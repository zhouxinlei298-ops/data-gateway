package org.apollo.data.gateway.infrastructure.framework.workflow;

import com.github.sparkzxl.cache.service.CacheService;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link WorkflowRuntimeRouteService} 单元测试。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
class WorkflowRuntimeRouteServiceTest {

    private CacheService cacheService;
    private WorkflowDefinitionRepository definitionRepository;
    private WorkflowTaskNodeRepository nodeRepository;
    private WorkflowTriggerRepository triggerRepository;
    private WorkflowMetricsService metricsService;
    private WorkflowRuntimeRouteService service;

    @BeforeEach
    void setUp() {
        cacheService = mock(CacheService.class);
        definitionRepository = mock(WorkflowDefinitionRepository.class);
        nodeRepository = mock(WorkflowTaskNodeRepository.class);
        triggerRepository = mock(WorkflowTriggerRepository.class);
        metricsService = mock(WorkflowMetricsService.class);
        service = new WorkflowRuntimeRouteService(
                cacheService, definitionRepository, nodeRepository, triggerRepository, metricsService);
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    @Test
    void getModelRouteReturnsCachedWhenHit() {
        WorkflowRuntimeModelRoute cached = new WorkflowRuntimeModelRoute()
                .setMatched(true)
                .setCandidates(List.of(new ModelRouteCandidate(10L, "wf-key", 1, "start", "START", "model-start", "projectCode", "projectCode")));
        when(cacheService.get(modelRouteKey("model-start"))).thenReturn(cached);

        WorkflowRuntimeModelRoute result = service.getModelRoute("model-start");

        assertThat(result).isSameAs(cached);
        verify(nodeRepository, never()).list(any(Wrapper.class));
    }

    @Test
    void getModelRouteReturnsEmptyWhenNoNodeMatches() {
        when(cacheService.get(modelRouteKey("model-empty"))).thenReturn(null);
        when(nodeRepository.list(any(Wrapper.class))).thenReturn(List.of());

        WorkflowRuntimeModelRoute result = service.getModelRoute("model-empty");

        assertThat(result.isMatched()).isFalse();
        verify(cacheService).set(eq(modelRouteKey("model-empty")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofSeconds(60)));
    }

    @Test
    void getModelRouteLoadsFromDbAndCachesWhenMiss() {
        when(cacheService.get(modelRouteKey("model-start"))).thenReturn(null);
        WorkflowDefinition definition = enabledDefinition(10L);
        WorkflowTrigger trigger = enabledTrigger(10L, "start", "model-start");
        WorkflowTaskNode startNode = node(10L, "start", "START", "model-start");
        when(nodeRepository.list(any(Wrapper.class))).thenReturn(List.of(startNode));
        when(definitionRepository.getById(10L)).thenReturn(definition);
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(trigger);
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode));
        // workflow route cache miss
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);

        WorkflowRuntimeModelRoute result = service.getModelRoute("model-start");

        assertThat(result.isMatched()).isTrue();
        ModelRouteCandidate candidate = result.singleCandidate();
        assertThat(candidate).isNotNull();
        assertThat(candidate.workflowId()).isEqualTo(10L);
        assertThat(candidate.nodeKey()).isEqualTo("start");
        assertThat(candidate.nodeType()).isEqualTo("START");
        verify(cacheService).set(eq(modelRouteKey("model-start")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofHours(12)));
    }

    @Test
    void getModelRouteWritesShortTtlEmptyWhenNodeBelongsToDisabledWorkflow() {
        when(cacheService.get(modelRouteKey("model-start"))).thenReturn(null);
        WorkflowTaskNode startNode = node(10L, "start", "START", "model-start");
        when(nodeRepository.list(any(Wrapper.class))).thenReturn(List.of(startNode));
        // definition disabled -> workflow route unmatched
        WorkflowDefinition disabled = enabledDefinition(10L);
        disabled.setStatus(Boolean.FALSE);
        when(definitionRepository.getById(10L)).thenReturn(disabled);
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);

        WorkflowRuntimeModelRoute result = service.getModelRoute("model-start");

        assertThat(result.isMatched()).isFalse();
        verify(cacheService).set(eq(modelRouteKey("model-start")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofSeconds(60)));
    }

    @Test
    void getModelRouteReturnsMultipleCandidatesWhenMultipleValidNodes() {
        when(cacheService.get(modelRouteKey("model-shared"))).thenReturn(null);
        WorkflowTaskNode node1 = node(10L, "a", "TASK", "model-shared");
        WorkflowTaskNode node2 = node(20L, "b", "TASK", "model-shared");
        when(nodeRepository.list(any(Wrapper.class))).thenReturn(List.of(node1, node2));
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);
        when(cacheService.get(workflowRouteKey(20L))).thenReturn(null);
        when(definitionRepository.getById(10L)).thenReturn(enabledDefinition(10L));
        when(definitionRepository.getById(20L)).thenReturn(enabledDefinition(20L));
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(enabledTrigger(10L, "start", "model-start"));
        when(triggerRepository.getByWorkflowId(20L)).thenReturn(enabledTrigger(20L, "start", "model-start"));
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(node1));
        when(nodeRepository.listByWorkflowId(20L)).thenReturn(List.of(node2));

        WorkflowRuntimeModelRoute result = service.getModelRoute("model-shared");

        assertThat(result.isMatched()).isTrue();
        assertThat(result.getCandidates()).hasSize(2);
        assertThat(result.singleCandidate()).isNull();
        verify(cacheService).set(eq(modelRouteKey("model-shared")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofHours(12)));
    }

    @Test
    void getWorkflowRouteReturnsCachedWhenHit() {
        WorkflowRuntimeRoute cached = WorkflowRuntimeRoute.empty();
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(cached);

        WorkflowRuntimeRoute result = service.getWorkflowRoute(10L);

        assertThat(result).isSameAs(cached);
        verify(definitionRepository, never()).getById(any());
    }

    @Test
    void getWorkflowRouteReturnsEmptyWhenDefinitionDisabled() {
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);
        WorkflowDefinition disabled = enabledDefinition(10L);
        disabled.setStatus(Boolean.FALSE);
        when(definitionRepository.getById(10L)).thenReturn(disabled);

        WorkflowRuntimeRoute result = service.getWorkflowRoute(10L);

        assertThat(result.isMatched()).isFalse();
        verify(cacheService).set(eq(workflowRouteKey(10L)), any(WorkflowRuntimeRoute.class), eq(Duration.ofSeconds(60)));
    }

    @Test
    void getWorkflowRouteReturnsEmptyWhenTriggerMissing() {
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);
        when(definitionRepository.getById(10L)).thenReturn(enabledDefinition(10L));
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(null);

        WorkflowRuntimeRoute result = service.getWorkflowRoute(10L);

        assertThat(result.isMatched()).isFalse();
    }

    @Test
    void getWorkflowRouteReturnsEmptyWhenNodesEmpty() {
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);
        when(definitionRepository.getById(10L)).thenReturn(enabledDefinition(10L));
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(enabledTrigger(10L, "start", "model-start"));
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of());

        WorkflowRuntimeRoute result = service.getWorkflowRoute(10L);

        assertThat(result.isMatched()).isFalse();
    }

    @Test
    void getWorkflowRouteLoadsAndCachesOnMiss() {
        when(cacheService.get(workflowRouteKey(10L))).thenReturn(null);
        WorkflowDefinition definition = enabledDefinition(10L);
        WorkflowTrigger trigger = enabledTrigger(10L, "start", "model-start");
        WorkflowTaskNode startNode = node(10L, "start", "START", "model-start");
        WorkflowTaskNode taskNode = node(10L, "task", "TASK", "model-task");
        when(definitionRepository.getById(10L)).thenReturn(definition);
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(trigger);
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskNode));

        WorkflowRuntimeRoute result = service.getWorkflowRoute(10L);

        assertThat(result.isMatched()).isTrue();
        assertThat(result.getWorkflowDefinition()).isSameAs(definition);
        assertThat(result.getWorkflowTrigger()).isSameAs(trigger);
        assertThat(result.getNodesBySourceModelCode()).containsKeys("model-start", "model-task");
        assertThat(result.getNodesByNodeKey()).containsKeys("start", "task");
        verify(cacheService).set(eq(workflowRouteKey(10L)), any(WorkflowRuntimeRoute.class), eq(Duration.ofHours(12)));
    }

    @Test
    void clearAllRouteCacheDeletesAllRouteKeys() {
        String modelPattern = CacheKeyDefinition.WORKFLOW_ROUTE_MODEL_ALL;
        String defPattern = CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION_ALL;
        when(cacheService.keys(modelPattern)).thenReturn(Set.of("k1", "k2"));
        when(cacheService.keys(defPattern)).thenReturn(Set.of("k3"));

        service.clearAllRouteCache();

        verify(cacheService).del("k1");
        verify(cacheService).del("k2");
        verify(cacheService).del("k3");
    }

    @Test
    void clearAllRouteCacheDoesNothingWhenNoKeys() {
        String modelPattern = CacheKeyDefinition.WORKFLOW_ROUTE_MODEL_ALL;
        String defPattern = CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION_ALL;
        when(cacheService.keys(modelPattern)).thenReturn(Set.of());
        when(cacheService.keys(defPattern)).thenReturn(null);

        service.clearAllRouteCache();

        verify(cacheService, never()).del(any(String.class));
    }

    @Test
    void warmUpWorkflowRouteWritesDefinitionAndAllModelRoutes() {
        WorkflowDefinition definition = enabledDefinition(10L);
        WorkflowTrigger trigger = enabledTrigger(10L, "start", "model-start");
        WorkflowTaskNode startNode = node(10L, "start", "START", "model-start");
        WorkflowTaskNode taskNode = node(10L, "task", "TASK", "model-task");
        when(definitionRepository.getById(10L)).thenReturn(definition);
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(trigger);
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode, taskNode));

        WorkflowRuntimeRoute result = service.warmUpWorkflowRoute(10L);

        assertThat(result.isMatched()).isTrue();
        verify(cacheService).set(eq(workflowRouteKey(10L)), any(WorkflowRuntimeRoute.class), eq(Duration.ofHours(12)));
        verify(cacheService).set(eq(modelRouteKey("model-start")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofHours(12)));
        verify(cacheService).set(eq(modelRouteKey("model-task")), any(WorkflowRuntimeModelRoute.class), eq(Duration.ofHours(12)));
    }

    @Test
    void warmUpWorkflowRoutePreservesOtherWorkflowCandidatesWhenRefreshingDuplicateNode() {
        WorkflowDefinition definition = enabledDefinition(10L);
        WorkflowTrigger trigger = enabledTrigger(10L, "start", "model-shared");
        WorkflowTaskNode startNode = node(10L, "start", "START", "model-shared");
        ModelRouteCandidate otherWorkflowCandidate = new ModelRouteCandidate(
                20L, "wf-20", 1, "task", "TASK", "model-shared", "projectCode", "/projectCode");
        ModelRouteCandidate oldCurrentWorkflowCandidate = new ModelRouteCandidate(
                10L, "wf-10", 1, "start", "START", "model-shared", "projectCode", "/projectCode");
        WorkflowRuntimeModelRoute existing = new WorkflowRuntimeModelRoute()
                .setMatched(true)
                .setCandidates(List.of(otherWorkflowCandidate, oldCurrentWorkflowCandidate));
        when(definitionRepository.getById(10L)).thenReturn(definition);
        when(triggerRepository.getByWorkflowId(10L)).thenReturn(trigger);
        when(nodeRepository.listByWorkflowId(10L)).thenReturn(List.of(startNode));
        when(cacheService.get(modelRouteKey("model-shared"))).thenReturn(existing);

        service.warmUpWorkflowRoute(10L);

        ArgumentCaptor<WorkflowRuntimeModelRoute> routeCaptor = ArgumentCaptor.forClass(WorkflowRuntimeModelRoute.class);
        verify(cacheService).set(eq(modelRouteKey("model-shared")), routeCaptor.capture(), eq(Duration.ofHours(12)));
        assertThat(routeCaptor.getValue().getCandidates())
                .extracting(ModelRouteCandidate::workflowId)
                .containsExactly(20L, 10L);
    }

    @Test
    void warmUpWorkflowRouteThrowsWhenUnmatched() {
        when(definitionRepository.getById(10L)).thenReturn(null);

        assertThatThrownBy(() -> service.warmUpWorkflowRoute(10L))
                .hasMessageContaining("工作流运行期路由构建失败");
        verify(cacheService, never()).set(any(String.class), any(), any(Duration.class));
    }

    private String modelRouteKey(String modelCode) {
        return StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_MODEL, modelCode);
    }

    private String workflowRouteKey(Long workflowId) {
        return StrUtil.format(CacheKeyDefinition.WORKFLOW_ROUTE_DEFINITION, workflowId);
    }

    private WorkflowDefinition enabledDefinition(Long id) {
        return new WorkflowDefinition()
                .setId(id)
                .setWorkflowKey("wf-" + id)
                .setVersion(1)
                .setBizType("PROJECT")
                .setOrchestrationEnabled(Boolean.TRUE)
                .setStatus(Boolean.TRUE);
    }

    private WorkflowTrigger enabledTrigger(Long workflowId, String nodeKey, String modelCode) {
        return new WorkflowTrigger()
                .setWorkflowId(workflowId)
                .setTriggerNodeKey(nodeKey)
                .setStartModelCode(modelCode)
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyExpr("/projectCode")
                .setStatus(Boolean.TRUE);
    }

    private WorkflowTaskNode node(Long workflowId, String nodeKey, String nodeType, String modelCode) {
        return new WorkflowTaskNode()
                .setWorkflowId(workflowId)
                .setNodeKey(nodeKey)
                .setNodeType(nodeType)
                .setSourceModelCode(modelCode)
                .setStatus(Boolean.TRUE);
    }
}
