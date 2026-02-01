package org.apollo.data.gateway.domain.model.dto.order;

import java.io.Serializable;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * <p>
 * 订单模型匹配DTO对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "OrderModelMatchDTO", description = "订单模型匹配DTO对象")
public class OrderModelMatchDTO implements Serializable {

    private static final long serialVersionUID = 5366608439370223699L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "模型编码")
    private String modelCode;

    @ApiModelProperty(value = "模型名称")
    private String modelName;

    @ApiModelProperty(value = "订单字段")
    private String orderField;

    @ApiModelProperty(value = "订单字段名称")
    private String orderFieldName;

    @ApiModelProperty(value = "状态：1-启用，0-禁用")
    private Boolean status;

}
