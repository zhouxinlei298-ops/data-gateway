package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;

import java.time.LocalDateTime;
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
    @ApiModelProperty(value = "批处理ID")
    private final String batchId;

    @ApiModelProperty(value = "批处理执行时间")
    private final LocalDateTime executionTime;

    @ApiModelProperty(value = "执行结果")
    private final Map<String, TaskExecutionResult> results;

    @ApiModelProperty(value = "成功数量")
    private final long successCount;

    @ApiModelProperty(value = "失败数量")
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
