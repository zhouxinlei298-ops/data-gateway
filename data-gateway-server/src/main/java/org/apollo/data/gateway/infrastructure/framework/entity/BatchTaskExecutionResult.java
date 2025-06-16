package org.apollo.data.gateway.infrastructure.framework.entity;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * description: 批量任务执行结果
 *
 * @author zhouxinlei
 * @since 2025-06-16 16:44:14
 */
public class BatchTaskExecutionResult {

    private final String batchId;
    private final LocalDateTime executionTime;
    private final Map<String, TaskExecutionResult> results;
    private final long successCount;
    private final long failedCount;

    public BatchTaskExecutionResult(
            String batchId,
            LocalDateTime executionTime,
            Map<String, TaskExecutionResult> results,
            long successCount,
            long failedCount) {
        this.batchId = batchId;
        this.executionTime = executionTime;
        this.results = results;
        this.successCount = successCount;
        this.failedCount = failedCount;
    }

    // Getters
    public String getBatchId() {
        return batchId;
    }

    public LocalDateTime getExecutionTime() {
        return executionTime;
    }

    public Map<String, TaskExecutionResult> getResults() {
        return results;
    }

    public long getSuccessCount() {
        return successCount;
    }

    public long getFailedCount() {
        return failedCount;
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
