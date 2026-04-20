package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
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
@Schema(description = "应用签名配置更新对象")
public class ApplicationSignatureUpdateDTO implements Serializable {

    private static final long serialVersionUID = -4571398485683140265L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "应用ID")
    @NotEmpty(message = "应用ID不能为空")
    private String appId;

    @Schema(description = "签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    @NotEmpty(message = "签名模式不能为空")
    private String signType;

    @Schema(description = "签名算法")
    @NotEmpty(message = "签名算法不能为空")
    private String signAlgorithm;

    @Schema(description = "访问密钥（AK）")
    @NotEmpty(message = "访问密钥不能为空")
    private String appKey;

    @Schema(description = "秘密密钥（SK）")
    @NotEmpty(message = "秘密密钥不能为空")
    private String appSecret;

    @Schema(description = "入参是否需要验签：1-需要验签；0-不需要验签")
    private Boolean verifySign;

    @Schema(description = "出参是否需要加签：1-需要加签；0-不需要加签")
    private Boolean addSign;

    @Schema(description = "算法名称")
    private String algorithmName;

}
