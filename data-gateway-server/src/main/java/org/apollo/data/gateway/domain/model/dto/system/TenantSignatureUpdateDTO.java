package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 租户签名更新对象。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "租户签名更新对象")
public class TenantSignatureUpdateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "id不能为空")
    private Long id;

    @Schema(description = "租户ID")
    @NotBlank(message = "租户ID不能为空")
    @Size(max = 64, message = "租户ID长度不能超过64")
    private String tenantId;

    @Schema(description = "访问密钥ID")
    @NotBlank(message = "访问密钥不能为空")
    @Size(max = 128, message = "访问密钥长度不能超过128")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "访问密钥只能包含字母、数字、下划线和短横线")
    private String accessKeyId;

    @Schema(description = "签名密钥；留空或回传掩码表示保留原值")
    @Size(max = 256, message = "签名密钥长度不能超过256")
    @ToString.Exclude
    private String accessKeySecret;

    @Schema(description = "签名算法")
    @NotBlank(message = "签名算法不能为空")
    private String signAlgorithm;

    @Schema(description = "密钥版本", example = "1")
    @NotNull(message = "密钥版本不能为空")
    private Integer keyVersion;

    @Schema(description = "启用状态")
    @NotNull(message = "启用状态不能为空")
    private Boolean status;
}
