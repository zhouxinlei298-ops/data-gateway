package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 应用签名配置导出VO对象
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
@Schema(description = "应用签名配置导出VO对象")
public class ApplicationSignatureExportVO implements Serializable {

    private static final long serialVersionUID = -8292047088107755355L;
    @Schema(description = "签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    private String signType;

    @Schema(description = "签名算法")
    private String signAlgorithm;

    @Schema(description = "访问密钥（AK）")
    private String appKey;

    @Schema(description = "秘密密钥（SK）")
    @ToString.Exclude
    private String appSecret;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "签名密钥版本")
    private Integer keyVersion;

}
