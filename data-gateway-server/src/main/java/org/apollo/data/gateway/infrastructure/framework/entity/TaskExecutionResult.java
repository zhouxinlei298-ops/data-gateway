package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * description: 单个任务执行结果
 *
 * @author zhouxinlei
 * @since 2025-06-16 16:43:09
 */
@Getter
@ApiModel(value = "TaskExecutionResult", description = "单个任务执行结果")
public class TaskExecutionResult {

    @ApiModelProperty(value = "任务ID")
    private final String taskId;

    @ApiModelProperty(value = "API模型编码")
    private final String modelCode;

    @ApiModelProperty(value = "API模型名称")
    private final String modelName;

    @ApiModelProperty(value = "是否成功")
    private final boolean success;

    @ApiModelProperty(value = "异常码")
    private final String errorCode;

    @ApiModelProperty(value = "异常信息")
    private final String errorMessage;

    @ApiModelProperty(value = "响应数据")
    private final Object data;

    @ApiModelProperty(value = "执行时间（毫秒）")
    private final long duration;

    @ApiModelProperty(value = "执行开始时间")
    private final LocalDateTime startTime;

    @ApiModelProperty(value = "执行结束时间")
    private final LocalDateTime endTime;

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
