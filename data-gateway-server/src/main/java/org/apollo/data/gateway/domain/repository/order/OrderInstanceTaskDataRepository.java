package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单实例任务数据 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
public interface OrderInstanceTaskDataRepository extends IService<OrderInstanceTaskData> {

    /**
     * 根据任务实例ID查询订单实例任务数据
     *
     * @param instanceId 任务实例ID
     * @return OrderInstanceTaskData
     */
    OrderInstanceTaskData getByTaskInstanceId(Long instanceId);
}
