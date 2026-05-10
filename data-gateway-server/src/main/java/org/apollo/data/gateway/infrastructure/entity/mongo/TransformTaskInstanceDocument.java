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
 * 数据转换任务实例 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "transform_task_instance")
@Schema(description = "数据转换任务实例")
public class TransformTaskInstanceDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 4692699980773911639L;

    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "任务唯一标识")
    @Indexed
    @Field("taskId")
    private String taskId;

    @Schema(description = "任务名称")
    @Field("taskName")
    private String taskName;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    @Field("rpcType")
    private String rpcType;

    @Schema(description = "请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @Schema(description = "请求格式：JSON、XML、FORM等")
    @Field("requestFormat")
    private String requestFormat;

    @Schema(description = "请求方法：GET、POST、PUT、DELETE等")
    @Field("requestMethod")
    private String requestMethod;

    @Schema(description = "请求头")
    @Field("requestHeaders")
    private String requestHeaders;

    @Schema(description = "原始请求头")
    @Field("originalHeaders")
    private String originalHeaders;

    @Schema(description = "目标请求头")
    @Field("targetHeaders")
    private String targetHeaders;

    @Schema(description = "源数据")
    @Field("sourceData")
    private String sourceData;

    @Schema(description = "源解密数据")
    @Field("sourceDecryptData")
    private String sourceDecryptData;

    @Schema(description = "目标数据")
    @Field("targetData")
    private String targetData;

    @Schema(description = "目标解密数据")
    @Field("targetDecryptData")
    private String targetDecryptData;

    @Schema(description = "重试次数")
    @Field("retryCount")
    private Integer retryCount;

    @Schema(description = "最大重试次数")
    @Field("maxRetries")
    private Integer maxRetries;

    @Schema(description = "状态：1-待处理，2-处理中，3-成功，4-失败")
    @Indexed
    @Field("status")
    private Integer status;

    @Schema(description = "过期时间（TTL索引，到时间自动删除文档）")
    @Indexed
    @Field("expireAt")
    private LocalDateTime expireAt;

    // ========== 非持久化字段（查询辅助） ==========

    @Schema(description = "源API模型编码")
    @org.springframework.data.annotation.Transient
    private String sourceModelCode;

    @Schema(description = "源API模型名称")
    @org.springframework.data.annotation.Transient
    private String sourceModelName;

    @Schema(description = "目标应用名称")
    @org.springframework.data.annotation.Transient
    private String targetAppName;

    @Schema(description = "目标API模型编码")
    @org.springframework.data.annotation.Transient
    private String targetModelCode;

    @Schema(description = "目标API模型名称")
    @org.springframework.data.annotation.Transient
    private String targetModelName;

    @Schema(description = "目标API响应Schema定义")
    @org.springframework.data.annotation.Transient
    private String targetResponseStructureDefinition;
}
