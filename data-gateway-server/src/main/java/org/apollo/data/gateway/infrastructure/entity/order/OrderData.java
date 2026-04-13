package org.apollo.data.gateway.infrastructure.entity.order;

import io.swagger.v3.oas.annotations.media.Schema;


import lombok.Data;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;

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

    private static final long serialVersionUID = -8431137242556328141L;

    @Schema(description = "订单创建标记")
    private boolean saveFlag;

    @Schema(description = "订单实例")
    private OrderInstanceDocument orderInstance;

    @Schema(description = "当前订单任务")
    private OrderInstanceTaskDocument currentTask;

    @Schema(description = "订单任务列表")
    private List<OrderInstanceTaskDocument> taskList;

}
