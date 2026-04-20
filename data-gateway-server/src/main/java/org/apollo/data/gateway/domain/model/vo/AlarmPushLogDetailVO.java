package org.apollo.data.gateway.domain.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;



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
@Schema(description = "告警推送日志详情VO")
public class AlarmPushLogDetailVO extends AlarmPushLogVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "原始推送内容JSON（完整）")
    private String content;

    @Schema(description = "可搜索的纯文本")
    private String plainText;

    @Schema(description = "消息类型：text, markdown, link, actionCard 等")
    private String msgType;

    @Schema(description = "请求URL")
    private String requestUrl;

    @Schema(description = "错误码")
    private String errorCode;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "响应内容")
    private String responseBody;
}
