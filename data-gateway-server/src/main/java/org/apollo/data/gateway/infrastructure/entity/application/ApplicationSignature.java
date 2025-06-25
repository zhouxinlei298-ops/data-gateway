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
@ApiModel(value = "ApplicationSignature对象", description = "应用签名配置")
public class ApplicationSignature implements Serializable {

    private static final long serialVersionUID = -7406235556255733522L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("签名模式:STANDARD_SIGNATURE,PARAMETER_ENCRYPTION,CUSTOM_ENCRYPTION")
    @TableField("sign_type")
    private String signType;

    @ApiModelProperty("签名算法")
    @TableField("sign_algorithm")
    private String signAlgorithm;

    @ApiModelProperty("访问密钥（AK）")
    @TableField("app_key")
    private String appKey;

    @ApiModelProperty("秘密密钥（SK）")
    @TableField("app_secret")
    private String appSecret;

    @ApiModelProperty("入参是否需要验签：1-需要验签；0-不需要验签")
    @TableField("verify_sign")
    private Boolean verifySign;

    @ApiModelProperty("出参是否需要加签：1-需要加签；0-不需要加签")
    @TableField("add_sign")
    private Boolean addSign;

    @ApiModelProperty("算法名称")
    @TableField("algorithm_name")
    private String algorithmName;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("创建人id")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private Long createdBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @ApiModelProperty("更新人id")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private Long updatedBy;
}
