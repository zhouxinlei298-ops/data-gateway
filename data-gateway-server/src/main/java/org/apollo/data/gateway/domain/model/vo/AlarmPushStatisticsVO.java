package org.apollo.data.gateway.domain.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 告警推送统计VO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "告警推送统计VO")
public class AlarmPushStatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "总推送数")
    private Integer totalCount;

    @Schema(description = "成功数")
    private Integer successCount;

    @Schema(description = "失败数")
    private Integer failedCount;

    @Schema(description = "成功率（%）")
    private Double successRate;

    @Schema(description = "平均耗时（毫秒）")
    private Long avgConsumingTime;

    @Schema(description = "各渠道统计")
    private List<ChannelStatisticsVO> channelStats;

    /**
     * 渠道统计VO
     */
    @Data
    public static class ChannelStatisticsVO implements Serializable {

        private static final long serialVersionUID = 1L;

        @Schema(description = "渠道代码：DINGTALK、WECHAT")
        private String channel;

        @Schema(description = "渠道名称")
        private String channelName;

        @Schema(description = "推送总数")
        private Integer count;

        @Schema(description = "成功数")
        private Integer successCount;

        @Schema(description = "失败数")
        private Integer failedCount;
    }
}
