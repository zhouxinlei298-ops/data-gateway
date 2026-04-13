package org.apollo.data.gateway.domain.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import com.alibaba.fastjson.JSONObject;


import lombok.Data;

import java.io.Serializable;

/**
 * 企业微信推送DTO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@Schema(description = "企业微信推送DTO")
public class WechatPushDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "访问令牌")
    private String accessToken;

    @Schema(description = "推送内容")
    private JSONObject content;
}
