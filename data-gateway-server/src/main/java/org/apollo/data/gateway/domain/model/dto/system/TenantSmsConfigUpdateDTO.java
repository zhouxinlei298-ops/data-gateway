package org.apollo.data.gateway.domain.model.dto.system;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serial;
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
 * 租户短信配置挂载更新对象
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
@Schema(description = "租户短信配置挂载更新对象")
public class TenantSmsConfigUpdateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "租户ID")
    @NotBlank(message = "租户ID不能为空")
    @Size(max = 64, message = "租户ID长度不能超过64")
    private String tenantId;

    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "id不能为空")
    private Long id;

    @Schema(description = "短信配置ID", example = "1")
    @NotNull(message = "短信配置不能为空")
    private Long smsConfigId;

    @Schema(description = "是否默认配置：0-否，1-是")
    @NotNull(message = "是否默认配置不能为空")
    private Boolean isDefault;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
