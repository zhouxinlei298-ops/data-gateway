package org.apollo.data.gateway.infrastructure.entity.application;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "ApplicationCrypto对象", description = "应用加密配置")
public class ApplicationCrypto implements Serializable {

    private static final long serialVersionUID = -9215255605458991027L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("加密类型（RSA,SM4,AES）")
    @TableField("crypto_type")
    private String cryptoType;

    @ApiModelProperty("算法名称")
    @TableField("algorithm_name")
    private String algorithmName;

    @ApiModelProperty("加密key")
    @TableField("crypto_key")
    private String cryptoKey;

    @ApiModelProperty("加密向量")
    @TableField("crypto_iv")
    private String cryptoIv;

    @ApiModelProperty("公钥")
    @TableField("public_key")
    private String publicKey;

    @ApiModelProperty("私钥")
    @TableField("private_key")
    private String privateKey;

    @ApiModelProperty("密钥过期时间")
    @TableField(value = "key_expire_time")
    private LocalDateTime keyExpireTime;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
