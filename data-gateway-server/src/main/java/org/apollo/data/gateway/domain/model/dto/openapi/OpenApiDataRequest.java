package org.apollo.data.gateway.domain.model.dto.openapi;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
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
@Schema(description = "对外统一接口DTO对象")
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenApiDataRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = -6929176649774849303L;
    @Schema(description = "接口编码")
    private String code;

    @Schema(description = "加密后的数据")
    private String param;

    @Override
    public String toString() {
        return "{" +
                "code='" + code + '\'' +
                ", param='" + param + '\'' +
                '}';
    }

}
