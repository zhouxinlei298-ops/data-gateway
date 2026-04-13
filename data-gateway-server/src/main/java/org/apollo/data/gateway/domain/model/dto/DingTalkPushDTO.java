package org.apollo.data.gateway.domain.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.alibaba.fastjson.JSONObject;


import lombok.Data;

import java.io.Serializable;

/**
 * 钉钉推送DTO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "钉钉推送DTO")
public class DingTalkPushDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "访问令牌")
    private String accessToken;

    @Schema(description = "签名")
    private String sign;

    @Schema(description = "时间戳")
    private String timestamp;

    @Schema(description = "推送内容")
    private JSONObject content;
}
