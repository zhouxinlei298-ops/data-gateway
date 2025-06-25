package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用签名配置更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ApplicationSignatureUpdateDTO", description = "应用签名配置更新对象")
public class ApplicationSignatureUpdateDTO implements Serializable {

    private static final long serialVersionUID = -2572405602490719934L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "应用ID")
    private String appId;

    @ApiModelProperty(value = "签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    private String signType;

    @ApiModelProperty(value = "签名算法")
    private String signAlgorithm;

    @ApiModelProperty(value = "访问密钥（AK）")
    private String appKey;

    @ApiModelProperty(value = "秘密密钥（SK）")
    private String appSecret;

    @ApiModelProperty(value = "入参是否需要验签：1-需要验签；0-不需要验签")
    private Boolean verifySign;

    @ApiModelProperty(value = "出参是否需要加签：1-需要加签；0-不需要加签")
    private Boolean addSign;

    @ApiModelProperty(value = "算法名称")
    private String algorithmName;

}
