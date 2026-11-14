package org.apollo.data.gateway.infrastructure.entity.application;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 应用签名配置
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_application_signature")
@Schema(description = "应用签名配置")
public class ApplicationSignature implements Serializable {

    private static final long serialVersionUID = -7406235556255733522L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    @TableField("sign_type")
    private String signType;

    @Schema(description = "签名算法")
    @TableField("sign_algorithm")
    private String signAlgorithm;

    @Schema(description = "访问密钥（AK）")
    @TableField("app_key")
    private String appKey;

    @Schema(description = "秘密密钥（SK）")
    @TableField("app_secret")
    private String appSecret;

    @Schema(description = "入参是否需要验签：1-需要验签；0-不需要验签")
    @TableField("verify_sign")
    private Boolean verifySign;

    @Schema(description = "出参是否需要加签：1-需要加签；0-不需要加签")
    @TableField("add_sign")
    private Boolean addSign;

    @Schema(description = "算法名称")
    @TableField("algorithm_name")
    private String algorithmName;

    @Schema(description = "签名密钥版本")
    @TableField("key_version")
    private Integer keyVersion;

    @Schema(description = "凭据状态：ACTIVE / RETIRING / REVOKED / EXPIRED")
    @TableField("credential_state")
    private String credentialState;

    @Schema(description = "是否允许验签")
    @TableField("enabled")
    private Boolean enabled;

    @Schema(description = "生效时间")
    @TableField("valid_from")
    private LocalDateTime validFrom;

    @Schema(description = "过期时间")
    @TableField("valid_until")
    private LocalDateTime validUntil;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;
}
