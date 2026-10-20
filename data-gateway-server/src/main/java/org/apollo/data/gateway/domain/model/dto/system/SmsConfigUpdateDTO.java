package org.apollo.data.gateway.domain.model.dto.system;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * <p>
 * 短信配置更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see Serializable
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "短信配置更新对象")
public class SmsConfigUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "id不能为空")
    private Long id;

    @Schema(description = "短信配置编码")
    @NotBlank(message = "短信配置编码不能为空")
    @Size(max = 64, message = "短信配置编码长度不能超过64")
    private String configCode;

    @Schema(description = "短信配置名称")
    @NotBlank(message = "短信配置名称不能为空")
    @Size(max = 128, message = "短信配置名称长度不能超过128")
    private String configName;

    @Schema(description = "短信厂商：ALIYUN,TENCENT")
    @NotBlank(message = "短信厂商不能为空")
    @Pattern(regexp = "ALIYUN|TENCENT", message = "短信厂商仅支持ALIYUN或TENCENT")
    private String provider;

    @Schema(description = "短信签名")
    @NotBlank(message = "短信签名不能为空")
    @Size(max = 64, message = "短信签名长度不能超过64")
    private String signName;

    @Schema(description = "访问密钥ID")
    @NotBlank(message = "访问密钥ID不能为空")
    @Size(max = 128, message = "访问密钥ID长度不能超过128")
    private String accessKeyId;

    @Schema(description = "访问密钥Secret。留空表示不修改")
    @Size(max = 256, message = "访问密钥Secret长度不能超过256")
    @ToString.Exclude
    private String accessKeySecret;

    @Schema(description = "腾讯云短信应用ID（SmsSdkAppId，非网关业务appId）")
    private String sdkAppId;

    @Schema(description = "地域")
    private String region;

    @Schema(description = "接入端点")
    private String endpoint;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @Schema(description = "备注")
    private String remark;

}
