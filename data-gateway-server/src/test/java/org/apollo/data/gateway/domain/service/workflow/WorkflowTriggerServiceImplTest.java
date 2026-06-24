package org.apollo.data.gateway.domain.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeRouteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowTriggerServiceImplTest {

    private WorkflowTriggerRepository workflowTriggerRepository;
    private WorkflowDefinitionRepository workflowDefinitionRepository;
    private WorkflowTaskNodeRepository workflowTaskNodeRepository;
    private WorkflowContextFieldRepository workflowContextFieldRepository;
    private WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private WorkflowTriggerServiceImpl service;

    @BeforeEach
    void setUp() {
        workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        workflowDefinitionRepository = mock(WorkflowDefinitionRepository.class);
        workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        workflowContextFieldRepository = mock(WorkflowContextFieldRepository.class);
        workflowRuntimeRouteService = mock(WorkflowRuntimeRouteService.class);
        service = new WorkflowTriggerServiceImpl(
                workflowTriggerRepository,
                workflowDefinitionRepository,
                workflowTaskNodeRepository,
                workflowContextFieldRepository,
                workflowRuntimeRouteService
        );
    }

    @Test
    void save_rejectsBusinessKeyDifferentFromStartNodeRecordKey() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(startNode());
        when(workflowContextFieldRepository.listByWorkflowId(1L)).thenReturn(List.of(
                contextField("tradeNo", "交易号", "$.tradeNo")
        ));

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setTriggerNodeKey("start")
                .setBusinessKeyCode("tradeNo");

        assertThatThrownBy(() -> service.save(saveDTO))
                .hasMessageContaining("触发规则业务标识必须与开始节点记录标识一致")
                .hasMessageContaining("projectCode")
                .hasMessageContaining("tradeNo");

        verify(workflowTriggerRepository, never()).save(any());
    }

    @Test
    void update_rejectsBusinessKeyDifferentFromStartNodeRecordKey() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(startNode());
        when(workflowContextFieldRepository.listByWorkflowId(1L)).thenReturn(List.of(
                contextField("tradeNo", "交易号", "$.tradeNo")
        ));

        WorkflowTriggerUpdateDTO updateDTO = new WorkflowTriggerUpdateDTO()
                .setId(10L)
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setTriggerNodeKey("start")
                .setBusinessKeyCode("tradeNo");

        assertThatThrownBy(() -> service.updateById(updateDTO))
                .hasMessageContaining("触发规则业务标识必须与开始节点记录标识一致")
                .hasMessageContaining("projectCode")
                .hasMessageContaining("tradeNo");

        verify(workflowTriggerRepository, never()).update(any(), any());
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
                .setRecordKeyCode("projectCode")
                .setRecordKeyName("项目编码")
                .setRecordKeyExpr("$.projectCode")
                .setStatus(true);
    }

    private WorkflowContextField contextField(String fieldKey, String fieldName, String sourceExpr) {
        return new WorkflowContextField()
                .setWorkflowId(1L)
                .setFieldKey(fieldKey)
                .setFieldName(fieldName)
                .setSourceExpr(sourceExpr)
                .setStatus(true);
    }
}
