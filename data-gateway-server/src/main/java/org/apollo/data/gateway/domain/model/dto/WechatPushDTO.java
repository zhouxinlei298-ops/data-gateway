package org.apollo.data.gateway.domain.model.dto;

import com.alibaba.fastjson.JSONObject;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 企业微信推送DTO
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Data
@ApiModel(description = "企业微信推送DTO")
public class WechatPushDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("访问令牌")
    private String accessToken;

    @ApiModelProperty("推送内容")
    private JSONObject content;
}
