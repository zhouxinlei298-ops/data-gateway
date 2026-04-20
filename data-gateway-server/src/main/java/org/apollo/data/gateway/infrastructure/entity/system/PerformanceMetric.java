package org.apollo.data.gateway.infrastructure.entity.system;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * API性能指标表
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_performance_metric")
@Schema(description = "API性能指标表")
public class PerformanceMetric implements Serializable {

    private static final long serialVersionUID = -3703764342778448246L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "应用类型")
    @TableField("app_type")
    private String appType;

    @Schema(description = "所属应用名称")
    @TableField("app_name")
    private String appName;

    @Schema(description = "API ID")
    @TableField("api_id")
    private Long apiId;

    @Schema(description = "API名称")
    @TableField("api_name")
    private String apiName;

    @Schema(description = "指标时间")
    @TableField("metric_time")
    private LocalDateTime metricTime;

    @Schema(description = "成功次数")
    @TableField("success_count")
    private Integer successCount;

    @Schema(description = "失败次数")
    @TableField("fail_count")
    private Integer failCount;

    @Schema(description = "平均响应时间（毫秒）")
    @TableField("avg_response_time")
    private BigDecimal avgResponseTime;

    @Schema(description = "最大响应时间（毫秒）")
    @TableField("max_response_time")
    private Integer maxResponseTime;

    @Schema(description = "最小响应时间（毫秒）")
    @TableField("min_response_time")
    private Integer minResponseTime;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
