package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeRepeatPolicyEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.WorkflowNodeTriggerModeEnum;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitMessage;
import org.apollo.data.gateway.infrastructure.framework.message.WorkflowRuntimeInitProducer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkflowRuntimeBootstrapServiceTest {

    @Test
    void bootstrapStartNodeSendsInitMessageAsynchronouslyWithTriggerNode() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeName("开始节点")
                .setNodeType("START")
                .setSourceModelCode("model-start")
                .setSourceModelName("项目创建模型");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setCurrentNode(startNode)
                .setContextData(Map.of("projectCode", "P001"));
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-start")
                .setSourceModelCode("model-start")
                .setStatus(3);
        taskInstance.setId(1001L);
        TaskExecutionResult result = new TaskExecutionResult(
                "task-start", "model-start", "项目创建模型", true, null, null, Map.of("ok", 1), 0L, null, null);
        BatchTaskExecutionResult batchResult = new BatchTaskExecutionResult(
                "batch-1", null, Map.of("task-start", result), 1, 0, List.of());

        service.dispatchRuntimeMessageIfNecessary(context, List.of(taskInstance), batchResult, Map.of("trace", "t-1"));

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        WorkflowRuntimeInitMessage message = captor.getValue();
        assertThat(message.getRuntimeContext()).isSameAs(context);
        assertThat(message.getLocalContextMap()).containsEntry("trace", "t-1");
        WorkflowNodeInstanceDocument nodeInstance = message.getCurrentNodeInstance();
        assertThat(nodeInstance).isNotNull();
        assertThat(nodeInstance.getWorkflowInstanceId()).isEqualTo("wf-1");
        assertThat(nodeInstance.getNodeKey()).isEqualTo("start");
        assertThat(nodeInstance.getStatus()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        assertThat(nodeInstance.getTransformTaskInstanceIds()).containsExactly(1001L);
        assertThat(nodeInstance.getOutput()).containsEntry("ok", 1);
    }

    @Test
    void bootstrapSkipsWhenCurrentTaskInstanceCannotBeBuilt() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        service.dispatchRuntimeMessageIfNecessary(new WorkflowRuntimeContext()
                .setNewInstance(false)
                .setCurrentNode(new WorkflowTaskNode()
                        .setNodeKey("task")
                        .setSourceModelCode("model-task")), List.of(), null, Map.of());

        verify(producer, never()).sendAsync(any());
    }

    @Test
    void bootstrapExistingStartNodeRetrySendsMessageForRuntimePersistence() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeName("开始节点")
                .setNodeType("START")
                .setSourceModelCode("model-start")
                .setSourceModelName("项目创建模型");
        WorkflowNodeInstanceDocument failedNodeInstance = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("start")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setStartNodeRequest(true)
                .setCurrentNode(startNode)
                .setCurrentNodeInstance(failedNodeInstance)
                .setContextData(Map.of("projectCode", "P001"));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-start")
                .setSourceModelCode("model-start")
                .setStatus(3);
        retryTaskInstance.setId(1002L);
        TaskExecutionResult result = new TaskExecutionResult(
                "task-start", "model-start", "项目创建模型", true, null, null, Map.of("ok", 1), 0L, null, null);
        BatchTaskExecutionResult batchResult = new BatchTaskExecutionResult(
                "batch-1", null, Map.of("task-start", result), 1, 0, List.of());

        service.dispatchRuntimeMessageIfNecessary(context, List.of(retryTaskInstance), batchResult, Map.of("trace", "t-1"));

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        WorkflowRuntimeInitMessage message = captor.getValue();
        assertThat(message.getRuntimeContext()).isSameAs(context);
        assertThat(message.getCurrentNodeInstance().getTransformTaskInstanceIds()).containsExactly(1002L);
        assertThat(message.getCurrentNodeInstance().getStatus()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
        assertThat(message.getCurrentNodeInstance().getOutput()).containsEntry("ok", 1);
    }

    @Test
    void bootstrapExistingTaskNodeRetrySendsMessageForRuntimePersistence() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        WorkflowTaskNode taskNode = new WorkflowTaskNode()
                .setNodeKey("task")
                .setNodeName("任务节点")
                .setNodeType("TASK")
                .setSourceModelCode("model-task")
                .setSourceModelName("项目确认模型");
        WorkflowNodeInstanceDocument failedNodeInstance = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("task")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_FAILED)
                .setTaskId("task-confirm")
                .setTransformTaskInstanceIds(List.of(1001L));
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setCurrentNode(taskNode)
                .setCurrentNodeInstance(failedNodeInstance)
                .setContextData(Map.of("projectCode", "P001"));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-confirm")
                .setStatus(3);
        retryTaskInstance.setId(1002L);
        TaskExecutionResult result = new TaskExecutionResult(
                "task-confirm", "model-task", "项目确认模型", true, null, null, Map.of("ok", 1), 0L, null, null);
        BatchTaskExecutionResult batchResult = new BatchTaskExecutionResult(
                "batch-1", null, Map.of("task-confirm", result), 1, 0, List.of());

        service.dispatchRuntimeMessageIfNecessary(context, List.of(retryTaskInstance), batchResult, Map.of("trace", "t-1"));

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        WorkflowRuntimeInitMessage message = captor.getValue();
        assertThat(message.getRuntimeContext()).isSameAs(context);
        assertThat(message.getCurrentNodeInstance().getNodeKey()).isEqualTo("task");
        assertThat(message.getCurrentNodeInstance().getTransformTaskInstanceIds()).containsExactly(1002L);
        assertThat(message.getCurrentNodeInstance().getStatus()).isEqualTo(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS);
    }

    @Test
    void bootstrapRepeatableTaskNodeCarriesCurrentRecordKeyValue() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        WorkflowTaskNode taskNode = new WorkflowTaskNode()
                .setNodeKey("trade")
                .setNodeName("交易节点")
                .setNodeType("TASK")
                .setSourceModelCode("model-trade")
                .setSourceModelName("交易模型")
                .setTriggerMode(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode())
                .setRecordKeyCode("tradeNo")
                .setRecordKeyName("交易编号")
                .setRecordKeyExpr("/tradeNo")
                .setRepeatPolicy(WorkflowNodeRepeatPolicyEnum.UPSERT.getCode());
        WorkflowNodeInstanceDocument runtimeNode = new WorkflowNodeInstanceDocument()
                .setWorkflowInstanceId("wf-1")
                .setNodeKey("trade")
                .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING)
                .setRecordKeyValue("T001");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setCurrentNode(taskNode)
                .setCurrentNodeInstance(runtimeNode)
                .setCurrentRequestData(Map.of("projectCode", "P001", "tradeNo", "T001"));
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-trade")
                .setSourceModelCode("model-trade")
                .setStatus(3);
        taskInstance.setId(1003L);

        service.dispatchRuntimeMessageIfNecessary(context, List.of(taskInstance), null, Map.of());

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        WorkflowNodeInstanceDocument nodeInstance = captor.getValue().getCurrentNodeInstance();
        assertThat(nodeInstance.getTriggerMode()).isEqualTo(WorkflowNodeTriggerModeEnum.REPEATABLE.getCode());
        assertThat(nodeInstance.getRecordKeyCode()).isEqualTo("tradeNo");
        assertThat(nodeInstance.getRecordKeyValue()).isEqualTo("T001");
        assertThat(nodeInstance.getInput()).containsEntry("tradeNo", "T001");
    }

    @Test
    void bootstrapDuplicateTaskNodeRepushStillSendsRuntimeMessageWhenTaskInstanceExists() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setDuplicate(true)
                .setCurrentNode(new WorkflowTaskNode()
                        .setNodeKey("task")
                        .setNodeType("TASK")
                        .setSourceModelCode("model-task")
                        .setSourceModelName("任务模型"))
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument()
                        .setWorkflowInstanceId("wf-1")
                        .setNodeKey("task")
                        .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-confirm")
                .setSourceModelCode("model-task")
                .setStatus(3);
        retryTaskInstance.setId(1002L);

        service.dispatchRuntimeMessageIfNecessary(context, List.of(retryTaskInstance), null, Map.of());

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        assertThat(captor.getValue().getCurrentNodeInstance().getNodeKey()).isEqualTo("task");
        assertThat(captor.getValue().getCurrentNodeInstance().getTransformTaskInstanceIds()).containsExactly(1002L);
    }

    @Test
    void bootstrapRepushSendsMessageWhenCurrentNodeInstanceMissingButTaskInstanceMatchesCurrentNode() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setCurrentNode(new WorkflowTaskNode()
                        .setNodeKey("task")
                        .setNodeType("TASK")
                        .setSourceModelCode("model-task")
                        .setSourceModelName("任务模型"));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-confirm")
                .setSourceModelCode("model-task")
                .setStatus(3);
        retryTaskInstance.setId(1002L);

        service.dispatchRuntimeMessageIfNecessary(context, List.of(retryTaskInstance), null, Map.of());

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        assertThat(captor.getValue().getCurrentNodeInstance().getNodeKey()).isEqualTo("task");
        assertThat(captor.getValue().getCurrentNodeInstance().getTransformTaskInstanceIds()).containsExactly(1002L);
    }

    @Test
    void bootstrapExistingStartNodeRetrySendsMessageEvenWhenContextMarkedDuplicate() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.empty());
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);
        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeName("开始节点")
                .setNodeType("START")
                .setSourceModelCode("model-start")
                .setSourceModelName("项目创建模型");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(false)
                .setDuplicate(true)
                .setStartNodeRequest(true)
                .setCurrentNode(startNode)
                .setCurrentNodeInstance(new WorkflowNodeInstanceDocument()
                        .setWorkflowInstanceId("wf-1")
                        .setNodeKey("start")
                        .setStatus(WorkflowRuntimeProgressService.NODE_STATUS_SUCCESS)
                        .setTransformTaskInstanceIds(List.of(1001L)))
                .setContextData(Map.of("projectCode", "P001"));
        TransformTaskInstanceDocument retryTaskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-start")
                .setSourceModelCode("model-start")
                .setStatus(3);
        retryTaskInstance.setId(1002L);

        service.dispatchRuntimeMessageIfNecessary(context, List.of(retryTaskInstance), null, Map.of("trace", "t-1"));

        ArgumentCaptor<WorkflowRuntimeInitMessage> captor = ArgumentCaptor.forClass(WorkflowRuntimeInitMessage.class);
        verify(producer).sendAsync(captor.capture());
        assertThat(captor.getValue().getCurrentNodeInstance().getNodeKey()).isEqualTo("start");
        assertThat(captor.getValue().getCurrentNodeInstance().getTransformTaskInstanceIds()).containsExactly(1002L);
    }

    @Test
    void bootstrapDoesNotThrowWhenMessageFailsBecauseLockIsReleasedByFilterFinally() {
        WorkflowRuntimeInitProducer producer = mock(WorkflowRuntimeInitProducer.class);
        when(producer.sendAsync(any())).thenReturn(Mono.error(new IllegalStateException("消息发送失败")));
        WorkflowRuntimeBootstrapService service = new WorkflowRuntimeBootstrapService(producer);

        WorkflowTaskNode startNode = new WorkflowTaskNode()
                .setNodeKey("start")
                .setNodeType("START")
                .setSourceModelCode("model-start");
        WorkflowRuntimeContext context = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setLockHolder(true)
                .setIdempotentRedisKey("workflow:idempotent:tenant-1:wf-1")
                .setCurrentNode(startNode);
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-start")
                .setSourceModelCode("model-start")
                .setStatus(3);
        taskInstance.setId(1001L);

        // fire-and-forget：发送失败不阻断主链路，锁由 WorkflowTriggerResolveApiFilter.doFinally 兜底释放
        assertThatCode(() -> service.dispatchRuntimeMessageIfNecessary(context, List.of(taskInstance), null, Map.of()))
                .doesNotThrowAnyException();
        // bootstrap 不主动释放锁
        assertThat(context.getIdempotentRedisKey()).isEqualTo("workflow:idempotent:tenant-1:wf-1");
    }
}
