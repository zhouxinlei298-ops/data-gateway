package org.apollo.data.gateway.domain.model.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 告警推送日志详情VO
 * 包含完整的 content 字段
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "告警推送日志详情VO")
public class AlarmPushLogDetailVO extends AlarmPushLogVO {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("原始推送内容JSON（完整）")
    private String content;

    @ApiModelProperty("可搜索的纯文本")
    private String plainText;

    @ApiModelProperty("消息类型：text, markdown, link, actionCard 等")
    private String msgType;

    @ApiModelProperty("请求URL")
    private String requestUrl;

    @ApiModelProperty("错误码")
    private String errorCode;

    @ApiModelProperty("错误信息")
    private String errorMessage;

    @ApiModelProperty("响应内容")
    private String responseBody;
}
