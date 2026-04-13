package org.apollo.data.gateway.domain.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 告警推送日志VO
 * 用于列表查询返回，不包含大字段
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "告警推送日志VO")
public class AlarmPushLogVO implements Serializable {

    private static final long serialVersionUID = -7080203161571423027L;
    @Schema(description = "ID")
    private Long id;

    @Schema(description = "推送渠道：DINGTALK、WECHAT")
    private String channel;

    @Schema(description = "推送渠道名称")
    private String channelName;

    @Schema(description = "告警标题")
    private String title;

    @Schema(description = "推送状态：SUCCESS、FAILED")
    private String status;

    @Schema(description = "推送状态名称")
    private String statusName;

    @Schema(description = "耗时（毫秒）")
    private Long consumingTime;

    @Schema(description = "请求IP")
    private String requestIp;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
