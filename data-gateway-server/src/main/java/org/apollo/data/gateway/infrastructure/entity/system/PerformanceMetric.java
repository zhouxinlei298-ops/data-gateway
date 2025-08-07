package org.apollo.data.gateway.infrastructure.entity.system;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "PerformanceMetric对象", description = "API性能指标表")
public class PerformanceMetric implements Serializable {

    private static final long serialVersionUID = -3703764342778448246L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("应用类型")
    @TableField("app_type")
    private String appType;

    @ApiModelProperty("所属应用名称")
    @TableField("app_name")
    private String appName;

    @ApiModelProperty("API ID")
    @TableField("api_id")
    private Long apiId;

    @ApiModelProperty("API名称")
    @TableField("api_name")
    private String apiName;

    @ApiModelProperty("指标时间")
    @TableField("metric_time")
    private LocalDateTime metricTime;

    @ApiModelProperty("成功次数")
    @TableField("success_count")
    private Integer successCount;

    @ApiModelProperty("失败次数")
    @TableField("fail_count")
    private Integer failCount;

    @ApiModelProperty("平均响应时间（毫秒）")
    @TableField("avg_response_time")
    private BigDecimal avgResponseTime;

    @ApiModelProperty("最大响应时间（毫秒）")
    @TableField("max_response_time")
    private Integer maxResponseTime;

    @ApiModelProperty("最小响应时间（毫秒）")
    @TableField("min_response_time")
    private Integer minResponseTime;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
