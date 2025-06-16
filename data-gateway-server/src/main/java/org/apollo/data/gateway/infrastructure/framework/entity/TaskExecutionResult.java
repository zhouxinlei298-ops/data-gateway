package org.apollo.data.gateway.infrastructure.framework.entity;

import lombok.Getter;

import java.time.LocalDateTime;

/**
 * description: 单个任务执行结果
 *
 * @author zhouxinlei
 * @since 2025-06-16 16:43:09
 */
@Getter
public class TaskExecutionResult {

    // Getters
    private final String modelCode;
    private final String modelName;
    private final boolean success;
    private final String errorCode;
    private final String errorMessage;
    private final Object data;
    // 执行时间（毫秒）
    private final long duration;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public TaskExecutionResult(
            String modelCode,
            String modelName,
            boolean success,
            String errorCode,
            String errorMessage,
            Object data,
            long duration,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        this.modelCode = modelCode;
        this.modelName = modelName;
        this.success = success;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.data = data;
        this.duration = duration;
        this.startTime = startTime;
        this.endTime = endTime;
    }

}
