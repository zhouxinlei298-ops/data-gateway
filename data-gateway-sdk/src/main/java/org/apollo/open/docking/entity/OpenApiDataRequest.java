package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * description: 对外统一接口单一对象请求参数
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:14:26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "OpenApiDataRequest", description = "对外统一接口单一对象请求参数")
public class OpenApiDataRequest<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "单一对象的数据")
    private T dataInfo;

}
