package org.apollo.data.gateway.domain.model.dto.openapi;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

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
@ApiModel(value = "OpenApiDataRequest", description = "对外统一接口DTO对象")
public class OpenApiDataSignFinalRequest implements Serializable {

    private static final long serialVersionUID = -4269922582516063095L;
    @ApiModelProperty(value = "时间戳")
    private String timestamp;

    @ApiModelProperty(value = "随机数")
    private String nonce;

    @ApiModelProperty(value = "签名")
    private String sign;

    private String param;

    private String signType;
    private BodyData body;
    private String cstNo;
    private String version;

    private String platNo;

    @NoArgsConstructor
    @Data
    public static class BodyData {

        @JsonProperty("code")
        private String code;

        @JsonProperty("param")
        private String param;
    }
}
