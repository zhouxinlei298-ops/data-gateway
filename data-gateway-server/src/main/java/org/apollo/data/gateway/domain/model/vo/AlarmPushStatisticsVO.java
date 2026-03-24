package org.apollo.data.gateway.domain.model.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(description = "告警推送统计VO")
public class AlarmPushStatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("总推送数")
    private Integer totalCount;

    @ApiModelProperty("成功数")
    private Integer successCount;

    @ApiModelProperty("失败数")
    private Integer failedCount;

    @ApiModelProperty("成功率（%）")
    private Double successRate;

    @ApiModelProperty("平均耗时（毫秒）")
    private Long avgConsumingTime;

    @ApiModelProperty("各渠道统计")
    private List<ChannelStatisticsVO> channelStats;

    /**
     * 渠道统计VO
     */
    @Data
    public static class ChannelStatisticsVO implements Serializable {

        private static final long serialVersionUID = 1L;

        @ApiModelProperty("渠道代码：DINGTALK、WECHAT")
        private String channel;

        @ApiModelProperty("渠道名称")
        private String channelName;

        @ApiModelProperty("推送总数")
        private Integer count;

        @ApiModelProperty("成功数")
        private Integer successCount;

        @ApiModelProperty("失败数")
        private Integer failedCount;
    }
}
