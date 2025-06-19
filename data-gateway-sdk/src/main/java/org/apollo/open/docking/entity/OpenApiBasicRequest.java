package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 对外统一接口请求对象
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:14:12
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "OpenApiBasicRequest", description = "对外统一接口请求参数")
public class OpenApiBasicRequest implements Serializable {

    private static final long serialVersionUID = -4838798431516615292L;
    @ApiModelProperty(value = "接口编码")
    private String code;

    @ApiModelProperty(value = "加密后的数据")
    private String param;

}

