package org.apollo.data.gateway.domain.model.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * description: 对外统一接口DTO对象
 *
 * @author zhouxinlei
 * @since 2025-06-09 14:18:41
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
@ToString(callSuper = true)
@Schema(description = "对外统一接口DTO对象")
public class OpenApiDataSignRequest extends OpenApiDataRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = -4269922582516063095L;
    @Schema(description = "时间戳")
    private String timestamp;

    @Schema(description = "随机数")
    private String nonce;

    @Schema(description = "签名")
    private String sign;
}
