package org.apollo.data.gateway.infrastructure.entity.application;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 应用加密配置
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_application_crypto")
@Schema(description = "应用加密配置")
public class ApplicationCrypto implements Serializable {

    private static final long serialVersionUID = -9215255605458991027L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "加密类型（RSA,SM4,AES）")
    @TableField("crypto_type")
    private String cryptoType;

    @Schema(description = "算法名称")
    @TableField("algorithm_name")
    private String algorithmName;

    @Schema(description = "加密key")
    @TableField("crypto_key")
    private String cryptoKey;

    @Schema(description = "加密向量")
    @TableField("crypto_iv")
    private String cryptoIv;

    @Schema(description = "公钥")
    @TableField("public_key")
    private String publicKey;

    @Schema(description = "私钥")
    @TableField("private_key")
    private String privateKey;

    @Schema(description = "密钥过期时间")
    @TableField(value = "key_expire_time")
    private LocalDateTime keyExpireTime;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
