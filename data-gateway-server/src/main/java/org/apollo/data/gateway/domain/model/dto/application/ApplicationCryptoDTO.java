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

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 应用加密配置DTO对象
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
@Schema(description = "应用加密配置DTO对象")
public class ApplicationCryptoDTO implements Serializable {

    private static final long serialVersionUID = -3707119947817901072L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "加密类型（RSA,SM4,AES）")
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
