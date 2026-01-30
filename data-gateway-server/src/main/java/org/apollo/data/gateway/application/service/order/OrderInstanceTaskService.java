package org.apollo.data.gateway.application.service.order;

import org.apollo.data.gateway.domain.model.vo.order.OrderInstanceTaskVO;
import org.apollo.data.gateway.domain.model.dto.order.OrderInstanceTaskDTO;
import java.util.List;

/**
 * <p>
 * 订单实例任务 服务类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderInstanceTaskService {


    /**
     * 订单实例任务集合条件查询
     * @param orderInstanceTaskDto: 订单实例任务DTO查询对象
     * @return List<OrderInstanceTaskVO>
     */
    List<OrderInstanceTaskVO> list(OrderInstanceTaskDTO orderInstanceTaskDto);

}
