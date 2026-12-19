package org.apollo.data.gateway.domain.service.workflow;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowDefinitionUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.workflow.WorkflowConfigValidateVO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WorkflowDefinitionServiceImplTest {

    private WorkflowDefinitionRepository workflowDefinitionRepository;
    private WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private WorkflowTriggerRepository workflowTriggerRepository;
    private WorkflowEdgeRepository workflowEdgeRepository;
    private WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private WorkflowActivationService workflowActivationService;
    private WorkflowDefinitionServiceImpl service;

    @BeforeEach
    void setUp() {
        workflowDefinitionRepository = mock(WorkflowDefinitionRepository.class);
        workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        workflowEdgeRepository = mock(WorkflowEdgeRepository.class);
        workflowRuntimeRouteService = mock(WorkflowRuntimeRouteService.class);
        workflowActivationService = new WorkflowActivationService(
                workflowDefinitionRepository,
                workflowTaskNodeRepository,
                workflowTriggerRepository,
                workflowEdgeRepository,
                workflowRuntimeRouteService
        );
        service = new WorkflowDefinitionServiceImpl(
                workflowDefinitionRepository,
                workflowTaskNodeRepository,
                workflowTriggerRepository,
                workflowEdgeRepository,
                workflowRuntimeRouteService,
                workflowActivationService
        );
    }

    @Test
    void updateStatusTrueEnablesValidDefinitionAndWarmsRoute() {
        WorkflowDefinition definition = workflowDefinition(false, false);
        when(workflowDefinitionRepository.getById(1L)).thenReturn(definition);
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of());
        when(workflowDefinitionRepository.updateById(any(WorkflowDefinition.class))).thenReturn(true);

        WorkflowConfigValidateVO result = service.updateStatus(1L, Boolean.TRUE);

        assertThat(result.getPassed()).isTrue();
        assertThat(definition.getStatus()).isTrue();
        verify(workflowDefinitionRepository).updateById(definition);
        verify(workflowRuntimeRouteService).warmUpWorkflowRoute(1L);
    }

    @Test
    void validateConfigIsReadOnlyAndDoesNotEnableDefinition() {
        WorkflowDefinition definition = workflowDefinition(false, false);
        when(workflowDefinitionRepository.getById(1L)).thenReturn(definition);
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of());

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isTrue();
        assertThat(definition.getStatus()).isFalse();
        verify(workflowDefinitionRepository, never()).updateById(any(WorkflowDefinition.class));
        verify(workflowRuntimeRouteService, never()).clearAllRouteCache();
        verify(workflowRuntimeRouteService, never()).warmUpWorkflowRoute(anyLong());
    }

    @Test
    void validateConfig_requiresStartTaskAndEndNodes() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, false));
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(node("start", "START", "project-create")));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of());

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isFalse();
        assertThat(result.getErrors()).contains("节点定义必须包含任务节点", "节点定义必须包含结束节点");
        verify(workflowDefinitionRepository, never()).updateById(any());
    }

    @Test
    void validateConfig_requiresTriggerNodeToBeStart() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, false));
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("task", "project-task", "projectCode", "/projectCode")));
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of());

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isFalse();
        assertThat(result.getErrors()).contains("触发节点必须是开始节点：task");
        verify(workflowDefinitionRepository, never()).updateById(any());
    }

    @Test
    void validateConfig_detectsCycleInEdges() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, true));
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        // task -> end -> task 形成环
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                edge("start", "task"),
                edge("task", "end"),
                edge("end", "task")
        ));

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isFalse();
        assertThat(result.getErrors()).anyMatch(err -> err.contains("环路"));
    }

    @Test
    void validateConfig_detectsUnreachableNodeFromStart() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, true));
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        // start 只连 end，task 不可达
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                edge("start", "end")
        ));

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isFalse();
        assertThat(result.getErrors()).anyMatch(err -> err.contains("无法从开始节点到达") && err.contains("task"));
    }

    @Test
    void validateConfig_detectsEndNotReachableFromStart() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, true));
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task"),
                node("end", "END", "project-end")
        ));
        when(workflowTriggerRepository.list(anyWrapper())).thenReturn(List.of(trigger("start", "project-create", "projectCode", "/projectCode")));
        // start -> task，end 不可达
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                edge("start", "task")
        ));

        WorkflowConfigValidateVO result = service.validateConfig(1L);

        assertThat(result.getPassed()).isFalse();
        assertThat(result.getErrors()).anyMatch(err -> err.contains("结束节点无法从开始节点到达"));
    }

    @Test
    void updateById_rejectsManualEnableFromDisabledDefinition() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, false));
        WorkflowDefinitionUpdateDTO updateDTO = new WorkflowDefinitionUpdateDTO()
                .setId(1L)
                .setWorkflowKey("projectPush")
                .setWorkflowName("项目推送")
                .setBizType("PROJECT")
                .setVersion(1)
                .setOrchestrationEnabled(false)
                .setStatus(true);

        assertThatThrownBy(() -> service.updateById(updateDTO))
                .hasMessageContaining("工作流定义不能手动启用");
        verify(workflowDefinitionRepository, never()).updateById(any());
    }

    @Test
    void deleteById_cascadesChildTablesBeforeRemovingDefinition() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, false));
        when(workflowDefinitionRepository.removeById(1L)).thenReturn(true);

        boolean result = service.deleteById(1L);

        assertThat(result).isTrue();
        // 三个子表按 workflowId 删除且先于主表删除
        InOrder inOrder = inOrder(workflowTaskNodeRepository, workflowEdgeRepository,
                workflowTriggerRepository, workflowDefinitionRepository);
        inOrder.verify(workflowTaskNodeRepository).deleteByWorkflowId(1L);
        inOrder.verify(workflowEdgeRepository).deleteByWorkflowId(1L);
        inOrder.verify(workflowTriggerRepository).deleteByWorkflowId(1L);
        inOrder.verify(workflowDefinitionRepository).removeById(1L);
        // 子表列表缓存与路由缓存失效
        verify(workflowTaskNodeRepository).clearListCache(1L);
        verify(workflowEdgeRepository).clearListCache(1L);
        verify(workflowTriggerRepository).clearTriggerListCache();
        verify(workflowRuntimeRouteService).clearAllRouteCache();
    }

    @Test
    void deleteById_rejectsEnabledDefinitionWithoutAnyDelete() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(true, false));

        assertThatThrownBy(() -> service.deleteById(1L))
                .hasMessageContaining("工作流已启用，不能删除已启用的工作流定义");
        verify(workflowTaskNodeRepository, never()).deleteByWorkflowId(anyLong());
        verify(workflowEdgeRepository, never()).deleteByWorkflowId(anyLong());
        verify(workflowTriggerRepository, never()).deleteByWorkflowId(anyLong());
        verify(workflowDefinitionRepository, never()).removeById(anyLong());
        verify(workflowRuntimeRouteService, never()).clearAllRouteCache();
    }

    @Test
    void deleteById_propagatesChildDeleteFailureForTransactionRollback() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(false, false));
        doThrow(new RuntimeException("节点删除失败")).when(workflowTaskNodeRepository).deleteByWorkflowId(1L);

        assertThatThrownBy(() -> service.deleteById(1L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("节点删除失败");
        // 子表删除失败即向上抛出，后续写操作与缓存清理不得执行；
        // deleteById 的 @Transactional(rollbackFor = Exception.class) 保证已执行的子表删除整体回滚
        verify(workflowEdgeRepository, never()).deleteByWorkflowId(anyLong());
        verify(workflowTriggerRepository, never()).deleteByWorkflowId(anyLong());
        verify(workflowDefinitionRepository, never()).removeById(anyLong());
        verify(workflowRuntimeRouteService, never()).clearAllRouteCache();
    }

    @Test
    @SuppressWarnings("unchecked")
    void createNewVersionSavesNodesAndEdgesInBatch() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition(true, false));
        when(workflowDefinitionRepository.list(any(Wrapper.class))).thenReturn(List.of(workflowDefinition(true, false)));
        when(workflowDefinitionRepository.save(any(WorkflowDefinition.class))).thenAnswer(invocation -> {
            WorkflowDefinition definition = invocation.getArgument(0);
            definition.setId(99L);
            return true;
        });
        when(workflowTaskNodeRepository.listByWorkflowId(1L)).thenReturn(List.of(
                node("start", "START", "project-create"),
                node("task", "TASK", "project-task")));
        when(workflowEdgeRepository.listByWorkflowId(1L)).thenReturn(List.of(edge("start", "task")));

        Long newWorkflowId = service.createNewVersion(1L);

        assertThat(newWorkflowId).isEqualTo(99L);
        // 3-2 ME-4：节点与连线各只做一次 saveBatch，不再逐条 INSERT
        verify(workflowTaskNodeRepository, times(1)).saveBatch(anyList());
        verify(workflowTaskNodeRepository, never()).save(any(WorkflowTaskNode.class));
        verify(workflowEdgeRepository, times(1)).saveBatch(anyList());
        verify(workflowEdgeRepository, never()).save(any(WorkflowEdge.class));
        // 复制内容等价：新节点/连线挂到新版本 ID，nodeKey/连线方向保持一致
        ArgumentCaptor<List<WorkflowTaskNode>> nodeCaptor = ArgumentCaptor.forClass(List.class);
        verify(workflowTaskNodeRepository).saveBatch(nodeCaptor.capture());
        assertThat(nodeCaptor.getValue())
                .extracting(WorkflowTaskNode::getWorkflowId, WorkflowTaskNode::getNodeKey, WorkflowTaskNode::getSourceModelCode)
                .containsExactly(tuple(99L, "start", "project-create"), tuple(99L, "task", "project-task"));
        ArgumentCaptor<List<WorkflowEdge>> edgeCaptor = ArgumentCaptor.forClass(List.class);
        verify(workflowEdgeRepository).saveBatch(edgeCaptor.capture());
        assertThat(edgeCaptor.getValue())
                .extracting(WorkflowEdge::getWorkflowId, WorkflowEdge::getFromNodeKey, WorkflowEdge::getToNodeKey)
                .containsExactly(tuple(99L, "start", "task"));
    }

    @SuppressWarnings("unchecked")
    private Wrapper<WorkflowTrigger> anyWrapper() {
        return any(Wrapper.class);
    }

    private WorkflowDefinition workflowDefinition(boolean status, boolean orchestrationEnabled) {
        return new WorkflowDefinition()
                .setId(1L)
                .setWorkflowKey("projectPush")
                .setWorkflowName("项目推送")
                .setBizType("PROJECT")
                .setVersion(1)
                .setOrchestrationEnabled(orchestrationEnabled)
                .setStatus(status);
    }

    private WorkflowTaskNode node(String nodeKey, String nodeType, String sourceModelCode) {
        return new WorkflowTaskNode()
                .setWorkflowId(1L)
                .setNodeKey(nodeKey)
                .setNodeName(nodeKey)
                .setNodeType(nodeType)
                .setSourceModelCode(sourceModelCode)
                .setStatus(true);
    }

    private WorkflowEdge edge(String from, String to) {
        return new WorkflowEdge()
                .setWorkflowId(1L)
                .setFromNodeKey(from)
                .setToNodeKey(to)
                .setStatus(true);
    }

    private WorkflowTrigger trigger(String triggerNodeKey, String startModelCode, String businessKeyCode, String businessKeyExpr) {
        return new WorkflowTrigger()
                .setWorkflowId(1L)
                .setTriggerType("MODEL")
                .setStartModelCode(startModelCode)
                .setTriggerNodeKey(triggerNodeKey)
                .setBusinessKeyCode(businessKeyCode)
                .setBusinessKeyName("项目编码")
                .setBusinessKeyExpr(businessKeyExpr)
                .setStatus(true);
    }
}
