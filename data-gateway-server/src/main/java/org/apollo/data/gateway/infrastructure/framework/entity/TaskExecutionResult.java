package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.v3.oas.annotations.media.Schema;


import java.time.LocalDateTime;

/**
 * description: 单个任务执行结果
 *
 * @author zhouxinlei
 * @since 2025-06-16 16:43:09
 */
@Schema(description = "单个任务执行结果")
public record TaskExecutionResult(@Schema(description = "任务ID") String taskId, @Schema(description = "API模型编码") String modelCode,
                                  @Schema(description = "API模型名称") String modelName, @Schema(description = "是否成功") boolean success,
                                  @Schema(description = "异常码") String errorCode, @Schema(description = "异常信息") String errorMessage,
                                  @Schema(description = "响应数据") Object data, @Schema(description = "执行时间（毫秒）") long duration,
                                  @Schema(description = "执行开始时间") LocalDateTime startTime,
                                  @Schema(description = "执行结束时间") LocalDateTime endTime) {

    public TaskExecutionResult(
            String taskId,
            String modelCode,
            String modelName,
            boolean success,
            String errorCode,
            String errorMessage,
            Object data,
            long duration,
            LocalDateTime startTime,
            LocalDateTime endTime) {
        this.taskId = taskId;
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
