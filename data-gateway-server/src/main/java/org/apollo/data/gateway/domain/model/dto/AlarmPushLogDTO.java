package org.apollo.data.gateway.domain.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 告警推送日志查询DTO
 * 租户ID从 RequestLocalContextHolder.getTenantId() 获取
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "告警推送日志查询DTO")
public class AlarmPushLogDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "搜索关键字（标题/内容模糊查询，为空时使用普通条件查询）")
    private String keyword;

    @Schema(description = "推送渠道：DINGTALK、WECHAT")
    private String channel;

    @Schema(description = "推送状态：SUCCESS、FAILED")
    private String status;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;
}
