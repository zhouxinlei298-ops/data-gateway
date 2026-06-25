package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.message.TaskRuntimeDataProducer;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeBootstrapService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeProgressService;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowRuntimeContext;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransformTaskInstancePersistFilterTest {

    @Test
    void shouldSendSingleMergedMessageWithWorkflowRuntimeData() {
        TaskRuntimeDataProducer taskRuntimeDataProducer = mock(TaskRuntimeDataProducer.class);
        WorkflowRuntimeBootstrapService bootstrapService = mock(WorkflowRuntimeBootstrapService.class);
        TransformTaskInstancePersistFilter filter = new TransformTaskInstancePersistFilter();
        ReflectionTestUtils.setField(filter, "taskRuntimeDataProducer", taskRuntimeDataProducer);
        ReflectionTestUtils.setField(filter, "workflowRuntimeBootstrapService", bootstrapService);

        ServerApiDataExchange exchange = mock(ServerApiDataExchange.class);
        Map<String, Object> attributes = new HashMap<>();
        WorkflowRuntimeContext workflowContext = new WorkflowRuntimeContext()
                .setWorkflowInstanceId("wf-1")
                .setNewInstance(true)
                .setIdempotentRedisKey("workflow:idempotent:tenant-1:wf-1")
                .setCurrentNode(new WorkflowTaskNode()
                        .setNodeKey("start")
                        .setNodeName("开始节点")
                        .setNodeType("START")
                        .setSourceModelCode("model-start")
                        .setSourceModelName("项目创建模型"));
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId("task-start")
                .setSourceModelCode("model-start")
                .setStatus(3);
        taskInstance.setId(1001L);
        attributes.put(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT, workflowContext);
        attributes.put(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST, List.of(taskInstance));
        attributes.put(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST, List.of());
        attributes.put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR,
                new BatchTaskExecutionResult("batch-1", LocalDateTime.now(), Map.of(), 1, 0, List.of()));
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_WORKFLOW_RUNTIME_CONTEXT))).thenReturn(workflowContext);
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_CURRENT_TRANSFORM_TASK_INSTANCE_LIST)))
                .thenReturn(List.of(taskInstance));
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_CURRENT_TASK_LOG_LIST))).thenReturn(List.of());
        when(exchange.getAttribute(eq(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR)))
                .thenReturn(attributes.get(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_ATTR));
        WorkflowNodeInstanceDocument nodeInstance = new WorkflowNodeInstanceDocument();
        nodeInstance.setId(2001L);
        nodeInstance.setNodeKey("start");
        nodeInstance.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        when(bootstrapService.buildCurrentNodeInstance(any(), any(), any())).thenReturn(nodeInstance);
        when(taskRuntimeDataProducer.sendAsync(any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.just("ok"));

        StepVerifier.create(filter.filter(exchange, chain))
                .expectNext("ok")
                .verifyComplete();

        // 合并后只发一条消息，携带工作流运行态
        verify(bootstrapService).buildCurrentNodeInstance(eq(workflowContext), any(), any());
        verify(taskRuntimeDataProducer).sendAsync(any(), any(), any(), eq(workflowContext), any());
    }
}
