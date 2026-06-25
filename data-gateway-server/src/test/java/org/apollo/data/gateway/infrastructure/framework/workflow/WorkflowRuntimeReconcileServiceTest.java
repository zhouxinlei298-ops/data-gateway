package org.apollo.data.gateway.infrastructure.framework.workflow;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.WorkflowNodeInstanceDocument;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
class WorkflowRuntimeReconcileServiceTest {

    @Mock
    private MongoTemplate mongoTemplate;
    @Mock
    private WorkflowRuntimeProgressService progressService;
    @Mock
    private WorkflowMetricsService metricsService;

    @InjectMocks
    private WorkflowRuntimeReconcileService reconcileService;

    @Test
    void shouldAdvanceWorkflowWhenTaskInstanceIsTerminal() {
        // 节点超时 RUNNING，关联任务实例已 SUCCESS
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(1001L);
        taskInstance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(1001L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(taskInstance);

        reconcileService.reconcileStaleRunningNodes();

        // 应该调用 progressByTaskInstances 推进工作流
        verify(progressService).progressByTaskInstances(anyList(), anyList());
    }

    @Test
    void shouldMarkFailedWhenTaskInstanceNotFound() {
        // 节点超时 RUNNING，关联任务实例不存在（MQ 完全丢失）
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(2002L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(null);

        reconcileService.reconcileStaleRunningNodes();

        // 应该标记节点为 FAILED
        ArgumentCaptor<Update> updateCaptor = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).updateFirst(any(Query.class), updateCaptor.capture(), eq(WorkflowNodeInstanceDocument.class));
        Object statusSet = updateCaptor.getValue().getUpdateObject().get("$set");
        assertThat(statusSet.toString()).contains("FAILED");

        // 应该触发工作流状态机推进
        verify(progressService).progressWorkflowInstance(anyString());
        // 不应该调用 progressByTaskInstances（没有任务实例可推进）
        verify(progressService, never()).progressByTaskInstances(anyList(), anyList());
    }

    @Test
    void shouldSkipWhenTaskInstanceStillRunning() {
        // 节点超时 RUNNING，但任务实例仍在处理中
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(3003L);
        taskInstance.setStatus(TaskStatusEnum.HANDING.getCode());
        WorkflowNodeInstanceDocument staleNode = staleRunningNode(3003L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(staleNode));
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(taskInstance);

        reconcileService.reconcileStaleRunningNodes();

        // 不应该推进也不应该标记失败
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
        // 第一个节点抛异常，第二个正常推进
        TransformTaskInstanceDocument taskInstance = new TransformTaskInstanceDocument();
        taskInstance.setId(5005L);
        taskInstance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        WorkflowNodeInstanceDocument badNode = new WorkflowNodeInstanceDocument();
        badNode.setId(1L);
        badNode.setWorkflowInstanceId("wf-bad");
        badNode.setNodeKey("node-bad");
        // currentTaskInstanceId 为 null → 进入 markNodeFailed，mock updateFirst 抛异常
        badNode.setCurrentTaskInstanceId(null);
        WorkflowNodeInstanceDocument goodNode = staleRunningNode(5005L);

        when(mongoTemplate.find(any(Query.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenReturn(List.of(badNode, goodNode));
        when(mongoTemplate.findOne(any(Query.class), eq(TransformTaskInstanceDocument.class)))
                .thenReturn(taskInstance);
        // badNode 的 updateFirst 抛异常
        when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(WorkflowNodeInstanceDocument.class)))
                .thenThrow(new RuntimeException("mongo error"));

        reconcileService.reconcileStaleRunningNodes();

        // goodNode 仍被处理
        verify(progressService, times(1)).progressByTaskInstances(anyList(), anyList());
    }

    private WorkflowNodeInstanceDocument staleRunningNode(Long taskInstanceId) {
        WorkflowNodeInstanceDocument node = new WorkflowNodeInstanceDocument();
        node.setId(taskInstanceId);
        node.setWorkflowInstanceId("wf-test");
        node.setNodeKey("node-test");
        node.setStatus(WorkflowRuntimeProgressService.NODE_STATUS_RUNNING);
        node.setCurrentTaskInstanceId(taskInstanceId);
        node.setStartedAt(LocalDateTime.now().minusMinutes(30));
        return node;
    }
}
