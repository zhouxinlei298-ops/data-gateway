package org.apollo.open.docking.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * description: 对外统一接口集合请求参数
 *
 * @author zhouxinlei
 * @since 2023-12-18 14:15:26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "OpenApiListRequest", description = "对外统一接口集合请求参数")
public class OpenApiListRequest<T> implements Serializable {

    private static final long serialVersionUID = -8999511137764336776L;
    @ApiModelProperty(value = "集合对象的数据")
    private List<T> dataList;

}
