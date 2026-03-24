package org.apollo.data.gateway.domain.model.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(description = "告警推送日志VO")
public class AlarmPushLogVO implements Serializable {

    private static final long serialVersionUID = -7080203161571423027L;
    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("推送渠道：DINGTALK、WECHAT")
    private String channel;

    @ApiModelProperty("推送渠道名称")
    private String channelName;

    @ApiModelProperty("告警标题")
    private String title;

    @ApiModelProperty("推送状态：SUCCESS、FAILED")
    private String status;

    @ApiModelProperty("推送状态名称")
    private String statusName;

    @ApiModelProperty("耗时（毫秒）")
    private Long consumingTime;

    @ApiModelProperty("请求IP")
    private String requestIp;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdTime;
}
