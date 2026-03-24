package org.apollo.data.gateway.domain.model.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 告警推送日志查询DTO
 * 租户ID从 RequestLocalContextHolder.getTenant() 获取
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@ApiModel(description = "告警推送日志查询DTO")
public class AlarmPushLogDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("搜索关键字（标题/内容模糊查询，为空时使用普通条件查询）")
    private String keyword;

    @ApiModelProperty("推送渠道：DINGTALK、WECHAT")
    private String channel;

    @ApiModelProperty("推送状态：SUCCESS、FAILED")
    private String status;

    @ApiModelProperty("开始时间")
    private LocalDateTime startTime;

    @ApiModelProperty("结束时间")
    private LocalDateTime endTime;
}
