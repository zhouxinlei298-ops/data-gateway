package org.apollo.data.gateway.infrastructure.entity.mongo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.phoenix.mongodb.entity.Entity;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 任务调用日志 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "transform_task_log")
@ApiModel(value = "TransformTaskLogDocument", description = "任务调用日志")
public class TransformTaskLogDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = -2984786903669252670L;

    @ApiModelProperty("租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @ApiModelProperty("请求ID")
    @Field("requestId")
    private Long requestId;

    @ApiModelProperty("任务ID")
    @Indexed
    @Field("taskId")
    private String taskId;

    @ApiModelProperty("任务实例ID")
    @Indexed
    @Field("instanceId")
    private Long instanceId;

    @ApiModelProperty("API模型编码")
    @Field("modelCode")
    private String modelCode;

    @ApiModelProperty("API模型名称")
    @Field("modelName")
    private String modelName;

    @ApiModelProperty("请求时间")
    @Field("requestTime")
    private LocalDateTime requestTime;

    @ApiModelProperty("响应时间")
    @Field("responseTime")
    private LocalDateTime responseTime;

    @ApiModelProperty("耗时（毫秒）")
    @Field("duration")
    private Long duration;

    @ApiModelProperty("请求方法：GET、POST、PUT、DELETE等")
    @Field("requestMethod")
    private String requestMethod;

    @ApiModelProperty("请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @ApiModelProperty("请求头")
    @Field("requestHeaders")
    private String requestHeaders;

    @ApiModelProperty("请求体")
    @Field("requestBody")
    private String requestBody;

    @ApiModelProperty("响应状态码")
    @Field("responseStatus")
    private Integer responseStatus;

    @ApiModelProperty("响应体")
    @Field("responseBody")
    private String responseBody;

    @ApiModelProperty("错误码")
    @Field("errorCode")
    private String errorCode;

    @ApiModelProperty("错误信息")
    @Field("errorMessage")
    private String errorMessage;

    @ApiModelProperty("IP地址")
    @Field("ipAddress")
    private String ipAddress;

    @ApiModelProperty("User-Agent")
    @Field("userAgent")
    private String userAgent;

    @ApiModelProperty("过期时间（TTL索引，到时间自动删除文档）")
    @Indexed(name = "expireAt_ttl_idx", expireAfterSeconds = 0)
    @Field("expireAt")
    private LocalDateTime expireAt;
}
