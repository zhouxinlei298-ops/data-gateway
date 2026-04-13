package org.apollo.data.gateway.infrastructure.entity.mongo;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import com.github.sparkzxl.mongodb.entity.Entity;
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
@Schema(description = "任务调用日志")
public class TransformTaskLogDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = -2984786903669252670L;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "请求ID")
    @Field("requestId")
    private Long requestId;

    @Schema(description = "任务ID")
    @Indexed
    @Field("taskId")
    private String taskId;

    @Schema(description = "任务实例ID")
    @Indexed
    @Field("instanceId")
    private Long instanceId;

    @Schema(description = "API模型编码")
    @Field("modelCode")
    private String modelCode;

    @Schema(description = "API模型名称")
    @Field("modelName")
    private String modelName;

    @Schema(description = "请求时间")
    @Field("requestTime")
    private LocalDateTime requestTime;

    @Schema(description = "响应时间")
    @Field("responseTime")
    private LocalDateTime responseTime;

    @Schema(description = "耗时（毫秒）")
    @Field("duration")
    private Long duration;

    @Schema(description = "请求方法：GET、POST、PUT、DELETE等")
    @Field("requestMethod")
    private String requestMethod;

    @Schema(description = "请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @Schema(description = "请求头")
    @Field("requestHeaders")
    private String requestHeaders;

    @Schema(description = "请求体")
    @Field("requestBody")
    private String requestBody;

    @Schema(description = "响应状态码")
    @Field("responseStatus")
    private Integer responseStatus;

    @Schema(description = "响应体")
    @Field("responseBody")
    private String responseBody;

    @Schema(description = "错误码")
    @Field("errorCode")
    private String errorCode;

    @Schema(description = "错误信息")
    @Field("errorMessage")
    private String errorMessage;

    @Schema(description = "IP地址")
    @Field("ipAddress")
    private String ipAddress;

    @Schema(description = "User-Agent")
    @Field("userAgent")
    private String userAgent;

    @Schema(description = "过期时间（TTL索引，到时间自动删除文档）")
    @Indexed
    @Field("expireAt")
    private LocalDateTime expireAt;
}
