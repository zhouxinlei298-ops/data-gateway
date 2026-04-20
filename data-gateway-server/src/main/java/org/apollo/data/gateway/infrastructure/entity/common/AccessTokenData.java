package org.apollo.data.gateway.infrastructure.entity.common;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonProperty;


import lombok.*;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.AppConstant;

import java.io.Serializable;

/**
 * description: AccessToken数据对象
 *
 * @author zhouxinlei
 * @since 2024-05-22 15:42:05
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "AccessToken数据对象")
public class AccessTokenData implements Serializable {

    private static final long serialVersionUID = 7710499720345923068L;
    @Schema(description = "访问令牌")
    @JsonProperty(value = AppConstant.ACCESS_TOKEN)
    private String accessToken;


    @Schema(description = "权限范围")
    private String scope;

    @Schema(description = "令牌类型，默认为Bearer，表示客户端应该使用Bearer关键字来在请求头中携带这个令牌")
    @JsonProperty(value = AppConstant.TOKEN_TYPE)
    private String tokenType;

    @Schema(description = "超时时间，单位秒")
    @JsonProperty(value = AppConstant.EXPIRES_IN)
    private Integer expiresIn;

}
