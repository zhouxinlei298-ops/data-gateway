package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import com.mongodb.client.result.UpdateResult;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 工作流补偿对账服务单元测试。
 *
 * @author zhouxinlei
 * @since 2026-06-25
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkflowRuntimeReconcileServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private WorkflowRuntimeProgressService progressService;
    @Mock
    private WorkflowMetricsService metricsService;
    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private WorkflowRuntimeReconcileService reconcileService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), any(), any(Duration.class)))
                .thenReturn(true);
    }

    @Test
    void shouldAdvanceWorkflowWhenTaskInstanceIsTerminal() {
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(1001L);
        taskInstance.setTenantId("tenant-1");
        taskInstance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(1001L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.find(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(List.of(taskInstance));

        reconcileService.reconcileStaleRunningNodes();

        ArgumentCaptor<Query> taskQueryCaptor = ArgumentCaptor.forClass(Query.class);
        verify(mongoTemplate).find(taskQueryCaptor.capture(), eq(TransformTaskInstanceDocument.class));
        assertThat(taskQueryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-1\"")
                .contains("\"_id\": 1001");
        verify(progressService).progressByTaskInstances(anyList(), anyList());
    }

    @Test
    void shouldMarkFailedWhenTaskInstanceNotFound() {
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(2002L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.find(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(List.of());
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(UpdateResult.acknowledged(1L, 1L, null));

        reconcileService.reconcileStaleRunningNodes();

        ArgumentCaptor<Query> queryCaptor = ArgumentCaptor.forClass(Query.class);
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(queryCaptor.capture(), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        assertThat(queryCaptor.getValue().getQueryObject().toJson())
                .contains("\"tenantId\": \"tenant-1\"")
                .contains("\"_id\": 2002");
        assertThat(updateCaptor.getValue().getUpdateObject().get("$set").toString()).contains("FAILED");

        verify(progressService).progressWorkflowInstance("wf-test", "tenant-1");
        verify(progressService, never()).progressByTaskInstances(anyList(), anyList());
    }

    @Test
    void shouldSkipWhenTaskInstanceStillRunning() {
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(3003L);
        taskInstance.setTenantId("tenant-1");
        taskInstance.setStatus(TaskStatusEnum.HANDING.getCode());
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(3003L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.find(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(List.of(taskInstance));

        reconcileService.reconcileStaleRunningNodes();

        verify(progressService, never()).progressByTaskInstances(anyList(), anyList());
        verify(mongoTemplate, never()).updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class));
    }

    @Test
    void shouldSkipWhenNoStaleNodesFound() {
        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of());

        reconcileService.reconcileStaleRunningNodes();

        verify(metricsService, never()).recordReconcile(any(Integer.class), any(Integer.class));
    }

    @Test
    void shouldContinueOnExceptionPerNode() {
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(5005L);
        taskInstance.setTenantId("tenant-1");
        taskInstance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        WorkflowNodeInstanceDocument badNode = new WorkflowNodeInstanceDocument();
        badNode.setId(1L);
        badNode.setWorkflowInstanceId("wf-bad");
        badNode.setNodeKey("node-bad");
        badNode.setCurrentTaskInstanceId(null);
        WorkflowNodeInstanceDocument goodNode = staleRunningNode(5005L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(badNode, goodNode));
        when(mongoTemplate.find(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(List.of(taskInstance));
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenThrow(new RuntimeException("mongo error"));

        reconcileService.reconcileStaleRunningNodes();

        verify(progressService, times(1)).progressByTaskInstances(anyList(), anyList());
    }

    @Test
    void shouldSkipWhenLockNotAcquired() {
        when(valueOperations.setIfAbsent(anyString(), any(), any(Duration.class)))
                .thenReturn(false);

        reconcileService.reconcileStaleRunningNodes();

        verify(mongoTemplate, never()).find(any(), eq(WorkflowNodeInstanceDocument.class));
        verify(progressService, never()).progressByTaskInstances(anyList(), anyList());
    }

    private WorkflowNodeInstanceDocument staleRunningNode(Long taskInstanceId) {
        WorkflowNodeInstanceDocument node = new WorkflowNodeInstanceDocument();
        node.setId(taskInstanceId);
        node.setTenantId("tenant-1");
        node.setWorkflowInstanceId("wf-test");
        node.setNodeKey("node-test");
        node.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        node.setCurrentTaskInstanceId(taskInstanceId);
        node.setStartedAt(LocalDateTime.now().minusMinutes(30));
        return node;
    }
}
