package org.apollo.data.gateway.infrastructure.entity.order;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 订单数据
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-28 16:08
 */
@Data
public class OrderData implements Serializable {

    private static final long serialVersionUID = 3147866827278768276L;
    @ApiModelProperty("订单实例")
    private OrderInstance orderInstance;

    @ApiModelProperty("当前订单任务")
    private OrderInstanceTask orderInstanceTask;

}
