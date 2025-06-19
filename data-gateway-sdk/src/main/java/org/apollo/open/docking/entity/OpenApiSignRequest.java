package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author leo
 * @version v1.0.0
 * @Description : 对外统一签名接口请求对象
 * @Create on : 2024/7/26 14:13
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "OpenApiSignRequest", description = "对外统一签名接口请求对象")
public class OpenApiSignRequest extends OpenApiBasicRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "时间戳")
    private String timestamp;

    @ApiModelProperty(value = "随机数")
    private String nonce;

    @ApiModelProperty(value = "签名")
    private String sign;

    @ApiModelProperty(value = "入参是否需要验签")
    private Boolean verifySign = true;

    @ApiModelProperty(value = "出参是否需要加签")
    private Boolean addSign = false;

}
