package org.apollo.data.gateway.infrastructure.entity.system;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * <p>
 * 短信配置
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see Serializable
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_sms_config")
@Schema(description = "短信配置")
public class SmsConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "短信配置编码")
    @TableField("config_code")
    private String configCode;

    @Schema(description = "短信配置名称")
    @TableField("config_name")
    private String configName;

    @Schema(description = "短信厂商：ALIYUN,TENCENT")
    @TableField("provider")
    private String provider;

    @Schema(description = "短信签名")
    @TableField("sign_name")
    private String signName;

    @Schema(description = "访问密钥ID")
    @TableField("access_key_id")
    private String accessKeyId;

    @Schema(description = "访问密钥Secret")
    @TableField(value = "access_key_secret",
            updateStrategy = com.baomidou.mybatisplus.annotation.FieldStrategy.NOT_NULL)
    private String accessKeySecret;

    @Schema(description = "腾讯云短信应用ID（SmsSdkAppId，非网关业务appId）")
    @TableField("sdk_app_id")
    private String sdkAppId;

    @Schema(description = "地域")
    @TableField("region")
    private String region;

    @Schema(description = "接入端点")
    @TableField("endpoint")
    private String endpoint;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "配置版本，用于缓存失效", example = "1")
    @TableField("config_version")
    private Long configVersion;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

}
