package org.apollo.data.gateway.domain.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentCaptor.forClass;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowTriggerServiceImplTest {

    private WorkflowTriggerRepository workflowTriggerRepository;
    private WorkflowDefinitionRepository workflowDefinitionRepository;
    private WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private WorkflowTriggerServiceImpl service;

    @BeforeEach
    void setUp() {
        workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        workflowDefinitionRepository = mock(WorkflowDefinitionRepository.class);
        workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        workflowRuntimeRouteService = mock(WorkflowRuntimeRouteService.class);
        service = new WorkflowTriggerServiceImpl(
                workflowTriggerRepository,
                workflowDefinitionRepository,
                workflowTaskNodeRepository,
                workflowRuntimeRouteService
        );
    }

    @Test
    void save_createsStartNodeFromTriggerRule() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.save(any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(null);
        when(workflowTaskNodeRepository.save(any())).thenReturn(true);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("projectCode")
                .setBusinessKeyExpr("$.projectCode")
                .setBusinessObjectNameCode("projectName")
                .setBusinessObjectName("projectName")
                .setBusinessObjectNameExpr("$.projectName");

        boolean result = service.save(saveDTO);

        assertThat(result).isTrue();
        ArgumentCaptor<WorkflowTrigger> triggerCaptor = forClass(WorkflowTrigger.class);
        verify(workflowTriggerRepository).save(triggerCaptor.capture());
        assertThat(triggerCaptor.getValue().getTriggerNodeKey()).isEqualTo("start");
        assertThat(triggerCaptor.getValue().getStartModelCode()).isEqualTo("project-create");
        assertThat(triggerCaptor.getValue().getBusinessKeyName()).isEqualTo("projectCode");
        assertThat(triggerCaptor.getValue().getBusinessKeyExpr()).isEqualTo("$.projectCode");
        assertThat(triggerCaptor.getValue().getBusinessObjectNameCode()).isEqualTo("projectName");
        assertThat(triggerCaptor.getValue().getBusinessObjectName()).isEqualTo("projectName");
        assertThat(triggerCaptor.getValue().getBusinessObjectNameExpr()).isEqualTo("$.projectName");

        ArgumentCaptor<WorkflowTaskNode> nodeCaptor = forClass(WorkflowTaskNode.class);
        verify(workflowTaskNodeRepository).save(nodeCaptor.capture());
        WorkflowTaskNode startNode = nodeCaptor.getValue();
        assertThat(startNode.getWorkflowId()).isEqualTo(1L);
        assertThat(startNode.getNodeKey()).isEqualTo("start");
        assertThat(startNode.getNodeName()).isEqualTo("开始");
        assertThat(startNode.getNodeType()).isEqualTo("START");
        assertThat(startNode.getSourceModelCode()).isEqualTo("project-create");
        assertThat(startNode.getRecordKeyCode()).isEqualTo("projectCode");
        assertThat(startNode.getRecordKeyName()).isEqualTo("projectCode");
        assertThat(startNode.getRecordKeyExpr()).isEqualTo("$.projectCode");
        assertThat(startNode.getTriggerMode()).isEqualTo("ONCE");
        assertThat(startNode.getRepeatPolicy()).isEqualTo("UPSERT");
        assertThat(startNode.getCompletionPolicy()).isEqualTo("FIRST_SUCCESS");
        assertThat(startNode.getStatus()).isTrue();
    }

    @Test
    void update_syncsExistingStartNodeFromTriggerRule() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.getById(10L)).thenReturn(new WorkflowTrigger().setId(10L).setWorkflowId(1L));
        when(workflowTriggerRepository.update(any(), any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(startNode());
        when(workflowTaskNodeRepository.updateById(any())).thenReturn(true);

        WorkflowTriggerUpdateDTO updateDTO = new WorkflowTriggerUpdateDTO()
                .setId(10L)
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setTriggerNodeKey("start")
                .setStartModelCode("project-update")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("项目编码")
                .setBusinessKeyExpr("$.projectCode")
                .setBusinessObjectNameCode("projectName")
                .setBusinessObjectName("项目名称")
                .setBusinessObjectNameExpr("$.projectName");

        boolean result = service.updateById(updateDTO);

        assertThat(result).isTrue();
        verify(workflowTriggerRepository).update(argThat(trigger ->
                "project-update".equals(trigger.getStartModelCode())
                        && "start".equals(trigger.getTriggerNodeKey())
                        && "项目编码".equals(trigger.getBusinessKeyName())
                        && "项目名称".equals(trigger.getBusinessObjectName())
                        && "$.projectName".equals(trigger.getBusinessObjectNameExpr())), any());
        verify(workflowTaskNodeRepository).updateById(argThat(node ->
                "start".equals(node.getNodeKey())
                        && "project-update".equals(node.getSourceModelCode())
                        && "projectCode".equals(node.getRecordKeyCode())
                        && "项目编码".equals(node.getRecordKeyName())
                        && "$.projectCode".equals(node.getRecordKeyExpr())
                        && "ONCE".equals(node.getTriggerMode())));
    }

    @Test
    void save_requiresBusinessKeyName() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyExpr("$.projectCode");

        assertThatThrownBy(() -> service.save(saveDTO))
                .hasMessageContaining("业务标识名称不能为空");

        verify(workflowTriggerRepository, never()).save(any());
    }

    @Test
    void save_requiresBusinessKeyExpression() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("projectCode");

        assertThatThrownBy(() -> service.save(saveDTO))
                .hasMessageContaining("业务标识取值表达式不能为空");

        verify(workflowTriggerRepository, never()).save(any());
    }

    @Test
    void save_allowsBusinessObjectNameNotInStartApiModelRequestFields() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.save(any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(null);
        when(workflowTaskNodeRepository.save(any())).thenReturn(true);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("projectCode")
                .setBusinessKeyExpr("$.projectCode")
                .setBusinessObjectNameCode("unknownProjectName");

        boolean result = service.save(saveDTO);

        assertThat(result).isTrue();
        verify(workflowTriggerRepository).save(argThat(trigger ->
                "unknownProjectName".equals(trigger.getBusinessObjectNameCode())));
    }

    @Test
    void save_keepsOptionalBusinessObjectNameWhenCodeIsBlank() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.save(any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(null);
        when(workflowTaskNodeRepository.save(any())).thenReturn(true);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("projectCode")
                .setBusinessKeyExpr("$.projectCode")
                .setBusinessObjectNameCode("")
                .setBusinessObjectName("旧对象名称")
                .setBusinessObjectNameExpr("$.oldName");

        boolean result = service.save(saveDTO);

        assertThat(result).isTrue();
        ArgumentCaptor<WorkflowTrigger> triggerCaptor = forClass(WorkflowTrigger.class);
        verify(workflowTriggerRepository).save(triggerCaptor.capture());
        assertThat(triggerCaptor.getValue().getBusinessObjectNameCode()).isEmpty();
        assertThat(triggerCaptor.getValue().getBusinessObjectName()).isEqualTo("旧对象名称");
        assertThat(triggerCaptor.getValue().getBusinessObjectNameExpr()).isEqualTo("$.oldName");
    }

    private WorkflowDefinition workflowDefinition() {
        return new WorkflowDefinition()
                .setId(1L)
                .setWorkflowKey("projectPush")
                .setWorkflowName("项目推送")
                .setBizType("PROJECT")
                .setVersion(1)
                .setStatus(false);
    }

    private WorkflowTaskNode startNode() {
        return new WorkflowTaskNode()
                .setWorkflowId(1L)
                .setNodeKey("start")
                .setNodeName("开始")
                .setNodeType("START")
                .setSourceModelCode("project-create")
                .setStatus(true);
    }

}
