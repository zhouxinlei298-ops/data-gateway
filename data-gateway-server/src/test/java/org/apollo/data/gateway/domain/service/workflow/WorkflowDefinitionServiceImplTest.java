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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
