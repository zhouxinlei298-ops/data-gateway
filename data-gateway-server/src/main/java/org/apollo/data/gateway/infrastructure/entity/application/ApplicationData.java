package org.apollo.data.gateway.infrastructure.entity.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用数据信息
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "ApplicationData对象", description = "应用数据信息")
public class ApplicationData implements Serializable {

    private static final long serialVersionUID = 5372931774750169507L;
    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("应用ID")
    private String appId;

    @ApiModelProperty("应用编码")
    private String appCode;

    @ApiModelProperty("应用名称")
    private String appName;

    @ApiModelProperty("应用类型：1-内部系统，2-第三方系统，3-合作伙伴")
    private Integer appType;

    @ApiModelProperty("应用描述")
    private String description;

    @ApiModelProperty("服务端点URL")
    private String endpoint;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty("加密类型（RSA,SM4,AES）")
    private String cryptoType;

    @ApiModelProperty("算法名称")
    private String cryptoAlgorithmName;

    @ApiModelProperty("加密key")
    private String cryptoKey;

    @ApiModelProperty("加密向量")
    private String cryptoIv;

    @ApiModelProperty("公钥")
    private String publicKey;

    @ApiModelProperty("私钥")
    private String privateKey;

    @ApiModelProperty("签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    private String signType;

    @ApiModelProperty("签名算法")
    private String signAlgorithm;

    @ApiModelProperty("访问密钥（AK）")
    private String appKey;

    @ApiModelProperty("秘密密钥（SK）")
    private String appSecret;

    @ApiModelProperty("入参是否需要验签：1-需要验签；0-不需要验签")
    private Boolean verifySign;

    @ApiModelProperty("出参是否需要加签：1-需要加签；0-不需要加签")
    private Boolean addSign;

    @ApiModelProperty("签名算法名称")
    private String signAlgorithmName;

}
