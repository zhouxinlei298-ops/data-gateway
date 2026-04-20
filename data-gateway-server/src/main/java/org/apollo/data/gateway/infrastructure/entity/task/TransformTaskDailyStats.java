package org.apollo.data.gateway.infrastructure.entity.task;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;


/**
 * <p>
 * 数据转换任务每日统计
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-04-19 10:53:57
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_transform_task_daily_stats")
@Schema(description = "数据转换任务每日统计")
public class TransformTaskDailyStats implements Serializable {

    private static final long serialVersionUID = -2378259744934874248L;
    @Schema(description = "主键ID", example = "1")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "任务唯一标识")
    @TableField("task_id")
    private String taskId;

    @Schema(description = "任务名称")
    @TableField("task_name")
    private String taskName;

    @Schema(description = "源应用ID")
    @TableField("source_app_id")
    private String sourceAppId;

    @Schema(description = "目标应用ID")
    @TableField("target_app_id")
    private String targetAppId;

    @Schema(description = "目标API模型编码")
    @TableField("target_model_code")
    private String targetModelCode;

    @Schema(description = "目标API模型名称")
    @TableField("target_model_name")
    private String targetModelName;

    @Schema(description = "统计日期")
    @TableField("stat_date")
    @JsonDeserialize(using = LocalDateDeserializer.class)
    @JsonSerialize(using = LocalDateSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate statDate;

    @Schema(description = "总调用次数", example = "1")
    @TableField("total_count")
    private Integer totalCount;

    @Schema(description = "成功次数", example = "1")
    @TableField("success_count")
    private Integer successCount;

    @Schema(description = "失败次数", example = "1")
    @TableField("failed_count")
    private Integer failedCount;

    @Schema(description = "平均耗时（毫秒）", example = "1")
    @TableField("avg_duration")
    private Long avgDuration;

    @Schema(description = "最大耗时（毫秒）", example = "1")
    @TableField("max_duration")
    private Long maxDuration;

    @Schema(description = "最小耗时（毫秒）", example = "1")
    @TableField("min_duration")
    private Long minDuration;

    @Schema(description = "总耗时（毫秒，用于重算平均值）", example = "1")
    @TableField("total_duration")
    private Long totalDuration;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    @TableField("updated_at")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

}
