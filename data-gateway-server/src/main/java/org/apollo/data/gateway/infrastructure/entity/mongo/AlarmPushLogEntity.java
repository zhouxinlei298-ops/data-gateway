package org.apollo.data.gateway.infrastructure.entity.mongo;

import com.github.sparkzxl.mongodb.entity.Entity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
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
@Schema(description = "告警推送日志实体")
public class AlarmPushLogEntity extends Entity<Long> implements Serializable {

    private static final long serialVersionUID = 8509905912552532505L;
    @Schema(description = "租户ID")
    @Indexed
    @Field("tenantId")
    private String tenantId;

    @Schema(description = "推送渠道：DINGTALK-钉钉，WECHAT-企业微信")
    @Field("channel")
    private String channel;

    @Schema(description = "推送渠道名称")
    @Field("channelName")
    private String channelName;

    @Schema(description = "告警标题")
    @Field("title")
    private String title;

    @Schema(description = "原始推送内容JSON（完整存储，用于详情展示）")
    @Field("content")
    private String content;

    @Schema(description = "可搜索的纯文本（从 content 提取，用于检索）")
    @Field("plainText")
    private String plainText;

    @Schema(description = "消息类型：text, markdown, link, actionCard 等")
    @Field("msgType")
    private String msgType;

    @Schema(description = "请求URL")
    @Field("requestUrl")
    private String requestUrl;

    @Schema(description = "推送状态：SUCCESS-成功，FAILED-失败")
    @Indexed
    @Field("status")
    private String status;

    @Schema(description = "错误码")
    @Field("errorCode")
    private String errorCode;

    @Schema(description = "错误信息")
    @Field("errorMessage")
    private String errorMessage;

    @Schema(description = "响应内容")
    @Field("responseBody")
    private String responseBody;

    @Schema(description = "耗时（毫秒）")
    @Field("consumingTime")
    private Long consumingTime;

    @Schema(description = "请求IP")
    @Field("requestIp")
    private String requestIp;

    @Schema(description = "是否删除")
    @Field("isDelete")
    private Boolean isDelete = false;

    @Schema(description = "过期时间（TTL索引，到时间自动删除文档）")
    @Indexed
    @Field("expireAt")
    private LocalDateTime expireAt;
}
