package org.apollo.data.gateway.infrastructure.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.phoenix.mongodb.entity.Entity;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 告警推送日志实体
 * 继承 phoenix-mongodb-starter 的 Entity 基类，自动获得审计字段
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Document(collection = "alarm_push_log")
@ApiModel(value = "AlarmPushLogEntity", description = "告警推送日志实体")
public class AlarmPushLogEntity extends Entity<Long> implements Serializable {
    private static final long serialVersionUID = 8594832228211299887L;

    // ========== 继承自父类的字段（自动填充）==========
    // private String id;              // 主键（MongoDB ObjectId）
    // private String createdBy;       // 创建人ID（自动填充）
    // private String createUserName;  // 创建人姓名（自动填充）
    // private LocalDateTime createdTime;  // 创建时间（自动填充）
    // private String updatedBy;       // 更新人ID（自动填充）
    // private String updateUserName;  // 更新人姓名（自动填充）
    // private LocalDateTime updatedTime;  // 更新时间（自动填充）

    // ========== 业务字段 ==========

    @ApiModelProperty("租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @ApiModelProperty("推送渠道：DINGTALK-钉钉，WECHAT-企业微信")
    @Field("channel")
    private String channel;

    @ApiModelProperty("推送渠道名称")
    @Field("channelName")
    private String channelName;

    @ApiModelProperty("告警标题")
    @Field("title")
    private String title;

    @ApiModelProperty("原始推送内容JSON（完整存储，用于详情展示）")
    @Field("content")
    private String content;

    @ApiModelProperty("可搜索的纯文本（从 content 提取，用于检索）")
    @Field("plainText")
    private String plainText;

    @ApiModelProperty("消息类型：text, markdown, link, actionCard 等")
    @Field("msgType")
    private String msgType;

    @ApiModelProperty("请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @ApiModelProperty("推送状态：SUCCESS-成功，FAILED-失败")
    @Indexed
    @Field("status")
    private String status;

    @ApiModelProperty("错误码")
    @Field("errorCode")
    private String errorCode;

    @ApiModelProperty("错误信息")
    @Field("errorMessage")
    private String errorMessage;

    @ApiModelProperty("响应内容")
    @Field("responseBody")
    private String responseBody;

    @ApiModelProperty("耗时（毫秒）")
    @Field("consumingTime")
    private Long consumingTime;

    @ApiModelProperty("请求IP")
    @Field("requestIp")
    private String requestIp;

    @ApiModelProperty("是否删除")
    @Field("isDelete")
    private Boolean isDelete = false;
}
