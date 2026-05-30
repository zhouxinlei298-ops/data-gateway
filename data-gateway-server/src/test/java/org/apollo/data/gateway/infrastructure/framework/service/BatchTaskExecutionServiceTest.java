package org.apollo.data.gateway.infrastructure.framework.service;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.entity.BatchTaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskExecutionResult;
import org.apollo.data.gateway.infrastructure.framework.service.TaskRpcExecutionService.TaskExecutionOutcome;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BatchTaskExecutionServiceTest {

    @Test
    void executeBatchKeepsOutcomeMatchedToItsSourceInstanceWhenTasksCompleteOutOfOrder() {
        TaskRpcExecutionService rpcExecutionService = mock(TaskRpcExecutionService.class);
        BatchTaskExecutionService service = new BatchTaskExecutionService();
        ReflectionTestUtils.setField(service, "taskRpcExecutionService", rpcExecutionService);

        TransformTaskInstanceDocument slow = taskInstance(1L, "slow-task", "same-model");
        TransformTaskInstanceDocument fast = taskInstance(2L, "fast-task", "same-model");
        when(rpcExecutionService.execute(slow, "127.0.0.1"))
                .thenReturn(Mono.delay(Duration.ofMillis(40)).map(ignored -> successfulOutcome(slow)));
        when(rpcExecutionService.execute(fast, "127.0.0.1"))
                .thenReturn(Mono.just(successfulOutcome(fast)));

        BatchTaskExecutionResult result = service.executeBatch(List.of(slow, fast), "127.0.0.1").block();

        assertThat(result).isNotNull();
        assertThat(result.getResults()).containsOnlyKeys("slow-task", "fast-task");
        assertThat(result.getResults().get("slow-task").getTaskId()).isEqualTo("slow-task");
        assertThat(result.getResults().get("fast-task").getTaskId()).isEqualTo("fast-task");
    }

    @Test
    void executeBatchMarksEachInstanceFailedAndCreatesLogsWhenBatchTimesOut() {
        TaskRpcExecutionService rpcExecutionService = mock(TaskRpcExecutionService.class);
        BatchTaskExecutionService service = new BatchTaskExecutionService();
        ReflectionTestUtils.setField(service, "taskRpcExecutionService", rpcExecutionService);

        TransformTaskInstanceDocument first = taskInstance(1L, "first-task", "first-model");
        TransformTaskInstanceDocument second = taskInstance(2L, "second-task", "second-model");
        when(rpcExecutionService.execute(first, "127.0.0.1")).thenReturn(Mono.never());
        when(rpcExecutionService.execute(second, "127.0.0.1")).thenReturn(Mono.never());

        StepVerifier.withVirtualTime(() -> service.executeBatch(List.of(first, second), "127.0.0.1"))
                .thenAwait(Duration.ofSeconds(36))
                .assertNext(result -> {
                    assertThat(result.getResults()).containsOnlyKeys("first-task", "second-task");
                    assertThat(result.getFailedCount()).isEqualTo(2);
                    assertThat(result.getTaskLogs()).hasSize(2);
                    assertThat(first.getStatus()).isEqualTo(TaskStatusEnum.FAILED.getCode());
                    assertThat(second.getStatus()).isEqualTo(TaskStatusEnum.FAILED.getCode());
                    assertThat(result.getTaskLogs())
                            .extracting(TransformTaskLogDocument::getInstanceId)
                            .containsExactlyInAnyOrder(1L, 2L);
                })
                .verifyComplete();
    }

    @Test
    void validateUniqueTaskIdsRejectsDuplicateTaskIdBeforeAggregationCanOverwriteResult() {
        BatchTaskExecutionService service = new BatchTaskExecutionService();

        assertThatThrownBy(() -> service.validateUniqueTaskIds(List.of(
                        taskInstance(1L, "duplicate-task", "first-model"),
                        taskInstance(2L, "duplicate-task", "second-model"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("重复 taskId");
    }

    private static TransformTaskInstanceDocument taskInstance(Long id, String taskId, String targetModelCode) {
        TransformTaskInstanceDocument instance = new TransformTaskInstanceDocument()
                .setTenantId("tenant-1")
                .setTaskId(taskId)
                .setTaskName(taskId)
                .setTargetModelCode(targetModelCode)
                .setTargetModelName(targetModelCode)
                .setRequestMethod("POST")
                .setRequestUrl("http://target/" + taskId)
                .setStatus(TaskStatusEnum.IN_HAND.getCode());
        instance.setId(id);
        return instance;
    }

    private static TaskExecutionOutcome successfulOutcome(TransformTaskInstanceDocument instance) {
        TaskExecutionResult result = new TaskExecutionResult(
                instance.getTaskId(),
                instance.getTargetModelCode(),
                instance.getTargetModelName(),
                true,
                null,
                null,
                instance.getTaskId() + "-data",
                1,
                LocalDateTime.now(),
                LocalDateTime.now());
        TransformTaskLogDocument log = new TransformTaskLogDocument()
                .setTenantId(instance.getTenantId())
                .setTaskId(instance.getTaskId())
                .setInstanceId(instance.getId())
                .setModelCode(instance.getTargetModelCode())
                .setModelName(instance.getTargetModelName());
        instance.setStatus(TaskStatusEnum.SUCCESS.getCode());
        return new TaskExecutionOutcome(result, log);
    }
}
