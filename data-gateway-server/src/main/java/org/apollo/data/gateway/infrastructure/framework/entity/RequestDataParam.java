package org.apollo.data.gateway.infrastructure.framework.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 请求数据参数实体类
 *
 * @author zhouxinlei
 * @since 2025-06-10 16:28:58
 */
@Data
@Accessors(chain = true)
@ApiModel(value = "RequestDataParam", description = "请求数据参数实体类")
public class RequestDataParam implements Serializable {

    private static final long serialVersionUID = -7766416235837573512L;
    @ApiModelProperty(value = "时间戳")
    private String timestamp;

    @ApiModelProperty(value = "随机数")
    private String nonce;

    @ApiModelProperty(value = "签名")
    private String sign;

    @ApiModelProperty(value = "应用ID")
    private String appId;

    @ApiModelProperty(value = "API模型编码")
    private String code;

    @ApiModelProperty(value = "请求参数")
    private String param;

}
