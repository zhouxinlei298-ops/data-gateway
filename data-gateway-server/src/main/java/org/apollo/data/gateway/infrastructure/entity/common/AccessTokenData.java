package org.apollo.data.gateway.infrastructure.entity.common;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * description: AccessTokenData实体类
 *
 * @author zhouxinlei
 */
@Data
@ApiModel(value = "AccessTokenData", description = "AccessTokenData实体类")
public class AccessTokenData implements Serializable {

    private static final long serialVersionUID = 2274201572678625921L;
    @ApiModelProperty("access_token")
    private String accessToken;

    @ApiModelProperty("有效期")
    private Long expiration;

    @ApiModelProperty("访问令牌头前缀")
    private String tokenType;

}
