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
 * 数据转换任务实例 MongoDB 文档
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Document(collection = "transform_task_instance")
@ApiModel(value = "TransformTaskInstanceDocument", description = "数据转换任务实例")
public class TransformTaskInstanceDocument extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 4692699980773911639L;

    @ApiModelProperty("租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @ApiModelProperty("任务唯一标识")
    @Indexed
    @Field("taskId")
    private String taskId;

    @ApiModelProperty("任务名称")
    @Field("taskName")
    private String taskName;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    @Field("rpcType")
    private String rpcType;

    @ApiModelProperty("请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    @Field("requestFormat")
    private String requestFormat;

    @ApiModelProperty("请求方法：GET、POST、PUT、DELETE等")
    @Field("requestMethod")
    private String requestMethod;

    @ApiModelProperty("请求头")
    @Field("requestHeaders")
    private String requestHeaders;

    @ApiModelProperty("源数据")
    @Field("sourceData")
    private String sourceData;

    @ApiModelProperty("源解密数据")
    @Field("sourceDecryptData")
    private String sourceDecryptData;

    @ApiModelProperty("目标数据")
    @Field("targetData")
    private String targetData;

    @ApiModelProperty("目标解密数据")
    @Field("targetDecryptData")
    private String targetDecryptData;

    @ApiModelProperty("重试次数")
    @Field("retryCount")
    private Integer retryCount;

    @ApiModelProperty("最大重试次数")
    @Field("maxRetries")
    private Integer maxRetries;

    @ApiModelProperty("状态：1-待处理，2-处理中，3-成功，4-失败")
    @Indexed
    @Field("status")
    private Integer status;

    @ApiModelProperty("过期时间（TTL索引，到时间自动删除文档）")
    @Indexed(name = "expireAt_ttl_idx", expireAfterSeconds = 0)
    @Field("expireAt")
    private LocalDateTime expireAt;

    // ========== 非持久化字段（查询辅助） ==========

    @ApiModelProperty("源API模型编码")
    @org.springframework.data.annotation.Transient
    private String sourceModelCode;

    @ApiModelProperty("源API模型名称")
    @org.springframework.data.annotation.Transient
    private String sourceModelName;

    @ApiModelProperty("目标应用名称")
    @org.springframework.data.annotation.Transient
    private String targetAppName;

    @ApiModelProperty("目标API模型编码")
    @org.springframework.data.annotation.Transient
    private String targetModelCode;

    @ApiModelProperty("目标API模型名称")
    @org.springframework.data.annotation.Transient
    private String targetModelName;

    @ApiModelProperty("目标API响应Schema定义")
    @org.springframework.data.annotation.Transient
    private String targetResponseStructureDefinition;
}
