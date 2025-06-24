package org.apollo.data.gateway.infrastructure.entity.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.domain.constant.AppConstant;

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
@ApiModel(value = "AccessTokenData", description = "AccessToken数据对象")
public class AccessTokenData implements Serializable {

    private static final long serialVersionUID = 7710499720345923068L;
    @ApiModelProperty(value = "访问令牌")
    @JsonProperty(value = AppConstant.ACCESS_TOKEN)
    private String accessToken;


    @ApiModelProperty(value = "权限范围")
    private String scope;

    @ApiModelProperty(value = "令牌类型，默认为Bearer，表示客户端应该使用Bearer关键字来在请求头中携带这个令牌")
    @JsonProperty(value = AppConstant.TOKEN_TYPE)
    private String tokenType;

    @ApiModelProperty(value = "超时时间，单位秒")
    @JsonProperty(value = AppConstant.EXPIRES_IN)
    private Integer expiresIn;

}
