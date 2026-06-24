package org.apollo.data.gateway.domain.service.workflow;

import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerSaveDTO;
import org.apollo.data.gateway.domain.model.dto.workflow.WorkflowTriggerUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiModelDataRepository;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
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
    private ApiModelRepository apiModelRepository;
    private ApiModelDataRepository apiModelDataRepository;
    private WorkflowRuntimeRouteService workflowRuntimeRouteService;
    private WorkflowTriggerServiceImpl service;

    @BeforeEach
    void setUp() {
        workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        workflowDefinitionRepository = mock(WorkflowDefinitionRepository.class);
        workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        apiModelRepository = mock(ApiModelRepository.class);
        apiModelDataRepository = mock(ApiModelDataRepository.class);
        workflowRuntimeRouteService = mock(WorkflowRuntimeRouteService.class);
        service = new WorkflowTriggerServiceImpl(
                workflowTriggerRepository,
                workflowDefinitionRepository,
                workflowTaskNodeRepository,
                apiModelRepository,
                apiModelDataRepository,
                workflowRuntimeRouteService
        );
    }

    @Test
    void save_createsStartNodeFromTriggerRule() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(apiModelRepository.getOne(any())).thenReturn(apiModelInfo());
        when(apiModelDataRepository.getOne(any())).thenReturn(
                apiModelData("projectCode", "项目编码", "$.body.projectCode"),
                apiModelData("projectName", "项目名称", "$.body.projectName")
        );
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.save(any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(null);
        when(workflowTaskNodeRepository.save(any())).thenReturn(true);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessKeyName("错误名称")
                .setBusinessKeyExpr("$.wrongProjectCode")
                .setBusinessObjectNameCode("projectName")
                .setBusinessObjectName("错误对象名称")
                .setBusinessObjectNameExpr("$.wrongProjectName");

        boolean result = service.save(saveDTO);

        assertThat(result).isTrue();
        ArgumentCaptor<WorkflowTrigger> triggerCaptor = forClass(WorkflowTrigger.class);
        verify(workflowTriggerRepository).save(triggerCaptor.capture());
        assertThat(triggerCaptor.getValue().getTriggerNodeKey()).isEqualTo("start");
        assertThat(triggerCaptor.getValue().getStartModelCode()).isEqualTo("project-create");
        assertThat(triggerCaptor.getValue().getBusinessKeyName()).isEqualTo("项目编码");
        assertThat(triggerCaptor.getValue().getBusinessKeyExpr()).isEqualTo("$.body.projectCode");
        assertThat(triggerCaptor.getValue().getBusinessObjectName()).isEqualTo("项目名称");
        assertThat(triggerCaptor.getValue().getBusinessObjectNameExpr()).isEqualTo("$.body.projectName");

        ArgumentCaptor<WorkflowTaskNode> nodeCaptor = forClass(WorkflowTaskNode.class);
        verify(workflowTaskNodeRepository).save(nodeCaptor.capture());
        WorkflowTaskNode startNode = nodeCaptor.getValue();
        assertThat(startNode.getWorkflowId()).isEqualTo(1L);
        assertThat(startNode.getNodeKey()).isEqualTo("start");
        assertThat(startNode.getNodeName()).isEqualTo("开始");
        assertThat(startNode.getNodeType()).isEqualTo("START");
        assertThat(startNode.getSourceModelCode()).isEqualTo("project-create");
        assertThat(startNode.getTriggerMode()).isEqualTo("ONCE");
        assertThat(startNode.getRepeatPolicy()).isEqualTo("UPSERT");
        assertThat(startNode.getCompletionPolicy()).isEqualTo("FIRST_SUCCESS");
        assertThat(startNode.getStatus()).isTrue();
    }

    @Test
    void update_syncsExistingStartNodeFromTriggerRule() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(apiModelRepository.getOne(any())).thenReturn(apiModelInfo());
        when(apiModelDataRepository.getOne(any())).thenReturn(
                apiModelData("projectCode", "项目编码", "$.body.projectCode"),
                apiModelData("projectName", "项目名称", "$.body.projectName")
        );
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
                        && "$.body.projectName".equals(trigger.getBusinessObjectNameExpr())), any());
        verify(workflowTaskNodeRepository).updateById(argThat(node ->
                "start".equals(node.getNodeKey())
                        && "project-update".equals(node.getSourceModelCode())
                        && "ONCE".equals(node.getTriggerMode())));
    }

    @Test
    void save_rejectsBusinessKeyNotInStartApiModelRequestFields() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(apiModelRepository.getOne(any())).thenReturn(apiModelInfo());
        when(apiModelDataRepository.getOne(any())).thenReturn(null);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("unknownProjectCode");

        assertThatThrownBy(() -> service.save(saveDTO))
                .hasMessageContaining("业务标识必须选择开始节点API模型的请求字段");

        verify(workflowTriggerRepository, never()).save(any());
    }

    @Test
    void save_rejectsBusinessObjectNameNotInStartApiModelRequestFields() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(apiModelRepository.getOne(any())).thenReturn(apiModelInfo());
        when(apiModelDataRepository.getOne(any())).thenReturn(
                apiModelData("projectCode", "项目编码", "$.body.projectCode"),
                (ApiModelData) null
        );

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessObjectNameCode("unknownProjectName");

        assertThatThrownBy(() -> service.save(saveDTO))
                .hasMessageContaining("业务对象名称必须选择开始节点API模型的请求字段");

        verify(workflowTriggerRepository, never()).save(any());
    }

    @Test
    void save_clearsOptionalBusinessObjectNameWhenCodeIsBlank() {
        when(workflowDefinitionRepository.getById(1L)).thenReturn(workflowDefinition());
        when(apiModelRepository.getOne(any())).thenReturn(apiModelInfo());
        when(apiModelDataRepository.getOne(any())).thenReturn(apiModelData("projectCode", "项目编码", "$.body.projectCode"));
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(workflowTriggerRepository.save(any())).thenReturn(true);
        when(workflowTaskNodeRepository.getByWorkflowIdAndNodeKey(1L, "start")).thenReturn(null);
        when(workflowTaskNodeRepository.save(any())).thenReturn(true);

        WorkflowTriggerSaveDTO saveDTO = new WorkflowTriggerSaveDTO()
                .setWorkflowId(1L)
                .setTriggerType("API_MODEL")
                .setStartModelCode("project-create")
                .setBusinessKeyCode("projectCode")
                .setBusinessObjectNameCode("")
                .setBusinessObjectName("旧对象名称")
                .setBusinessObjectNameExpr("$.oldName");

        boolean result = service.save(saveDTO);

        assertThat(result).isTrue();
        ArgumentCaptor<WorkflowTrigger> triggerCaptor = forClass(WorkflowTrigger.class);
        verify(workflowTriggerRepository).save(triggerCaptor.capture());
        assertThat(triggerCaptor.getValue().getBusinessObjectNameCode()).isNull();
        assertThat(triggerCaptor.getValue().getBusinessObjectName()).isNull();
        assertThat(triggerCaptor.getValue().getBusinessObjectNameExpr()).isNull();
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

    private ApiModelInfo apiModelInfo() {
        return new ApiModelInfo()
                .setId(100L)
                .setCode("project-create")
                .setStatus(true);
    }

    private ApiModelData apiModelData(String fieldCode, String fieldName, String fieldPath) {
        return new ApiModelData()
                .setId(1000L)
                .setModelId(100L)
                .setDataType("request")
                .setFieldCode(fieldCode)
                .setFieldName(fieldName)
                .setFieldPath(fieldPath)
                .setStatus(true);
    }
}
