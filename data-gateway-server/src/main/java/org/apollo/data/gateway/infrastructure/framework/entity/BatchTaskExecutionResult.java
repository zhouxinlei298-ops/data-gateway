package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * description: 批量任务执行结果
 *
 * @author zhouxinlei
 * @since 2025-06-16 16:44:14
 */
@Getter
public class BatchTaskExecutionResult {

    // Getters
    @Schema(description = "批处理ID")
    private final String batchId;

    @Schema(description = "批处理执行时间")
    private final LocalDateTime executionTime;

    @Schema(description = "执行结果")
    private final Map<String, TaskExecutionResult> results;

    @Schema(description = "成功数量")
    private final long successCount;

    @Schema(description = "失败数量")
    private final long failedCount;

    @Schema(description = "任务执行日志")
    private final List<TransformTaskLogDocument> taskLogs;

    public BatchTaskExecutionResult(
            String batchId,
            LocalDateTime executionTime,
            Map<String, TaskExecutionResult> results,
            long successCount,
            long failedCount,
            List<TransformTaskLogDocument> taskLogs) {
        this.batchId = batchId;
        this.executionTime = executionTime;
        this.results = results;
        this.successCount = successCount;
        this.failedCount = failedCount;
        this.taskLogs = taskLogs;
    }

    // 计算总体执行时间
    public long getTotalDuration() {
        return results.values().stream()
                .mapToLong(TaskExecutionResult::getDuration)
                .sum();
    }

    // 获取平均执行时间
    public long getAverageDuration() {
        if (results.isEmpty()) {
            return 0;
        }
        return getTotalDuration() / results.size();
    }

}
