package org.apollo.gateway.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serial;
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
@Schema(description = "应用数据信息")
public class ApplicationData implements Serializable {

    @Serial
    private static final long serialVersionUID = 7473064255037053876L;
    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "应用类型")
    private String appType;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "应用描述")
    private String description;

    @Schema(description = "服务端点URL")
    private String endpoint;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @Schema(description = "加密类型（RSA,SM4,AES）")
    private String cryptoType;

    @Schema(description = "算法名称")
    private String cryptoAlgorithmName;

    @Schema(description = "加密key")
    private String cryptoKey;

    @Schema(description = "加密向量")
    private String cryptoIv;

    @Schema(description = "公钥")
    private String publicKey;

    @Schema(description = "私钥")
    private String privateKey;

    @Schema(description = "签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    private String signType;

    @Schema(description = "签名算法")
    private String signAlgorithm;

    @Schema(description = "访问密钥（AK）")
    private String appKey;

    @Schema(description = "秘密密钥（SK）")
    private String appSecret;

    @Schema(description = "入参是否需要验签：1-需要验签；0-不需要验签")
    private Boolean verifySign;

    @Schema(description = "出参是否需要加签：1-需要加签；0-不需要加签")
    private Boolean addSign;

    @Schema(description = "签名算法名称")
    private String signAlgorithmName;

    /**
     * 签名密钥版本，用于后续多版本密钥与轮换。
     */
    @Schema(description = "签名密钥版本")
    private Integer keyVersion;

}
