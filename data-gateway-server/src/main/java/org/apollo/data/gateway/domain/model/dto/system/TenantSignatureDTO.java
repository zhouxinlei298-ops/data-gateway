package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * 租户签名查询对象。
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
@Schema(description = "租户签名查询对象")
public class TenantSignatureDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "访问密钥ID")
    private String accessKeyId;

    @Schema(description = "签名算法")
    private String signAlgorithm;

    @Schema(description = "密钥版本", example = "1")
    private Integer keyVersion;

    @Schema(description = "启用状态")
    private Boolean status;
}
