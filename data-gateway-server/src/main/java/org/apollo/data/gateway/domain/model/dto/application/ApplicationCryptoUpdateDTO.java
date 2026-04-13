package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;


import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 应用加密配置更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "应用加密配置更新对象")
public class ApplicationCryptoUpdateDTO implements Serializable {

    private static final long serialVersionUID = -2718600196579471979L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "应用ID")
    @NotEmpty(message = "应用ID不能为空")
    private String appId;

    @Schema(description = "加密类型（RSA,SM4,AES）")
    @NotEmpty(message = "加密类型不能为空")
    private String cryptoType;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "加密key")
    private String cryptoKey;

    @Schema(description = "加密向量")
    private String cryptoIv;

    @Schema(description = "公钥")
    private String publicKey;

    @Schema(description = "私钥")
    private String privateKey;

    @Schema(description = "密钥过期时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime keyExpireTime;

}
