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
 * 短信模板配置保存对象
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
@Schema(description = "短信模板配置保存对象")
public class SmsTemplateSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "短信配置ID", example = "1")
    @NotNull(message = "短信配置不能为空")
    private Long smsConfigId;

    @Schema(description = "业务模板编码，对应SmsTemplateEnum枚举名")
    @NotBlank(message = "业务模板编码不能为空")
    @Size(max = 64, message = "业务模板编码长度不能超过64")
    private String templateCode;

    @Schema(description = "模板名称")
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 128, message = "模板名称长度不能超过128")
    private String templateName;

    @Schema(description = "云厂商模板ID")
    @NotBlank(message = "云厂商模板ID不能为空")
    @Size(max = 128, message = "云厂商模板ID长度不能超过128")
    private String providerTemplateId;

    @Schema(description = "内容模板")
    @NotBlank(message = "内容模板不能为空")
    private String contentTemplate;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @Schema(description = "备注")
    private String remark;

}
