package org.apollo.data.gateway.domain.model.dto.openapi;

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
@ApiModel(value = "OpenApiDataRequest", description = "对外统一接口DTO对象")
public class OpenApiDataRequest implements Serializable {

    private static final long serialVersionUID = 2976852333014061129L;
    @ApiModelProperty(value = "接口编码")
    private String code;

    @ApiModelProperty(value = "加密后的数据")
    private String param;

    @Override
    public String toString() {
        return "{" +
                "code='" + code + '\'' +
                ", param='" + param + '\'' +
                '}';
    }

}
