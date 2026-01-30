package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTask;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单实例任务 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderInstanceTaskRepository extends IService<OrderInstanceTask> {

    /**
     * 根据订单实例ID和任务编码查询订单实例任务
     *
     * @param orderInstanceId 订单实例ID
     * @param taskCode        任务编码
     * @return OrderInstanceTask
     */
    OrderInstanceTask getByTaskCode(Long orderInstanceId, String taskCode);

    /**
     * 更新订单实例任务
     *
     * @param orderInstanceTask 订单实例任务
     */
    void updateTaskById(OrderInstanceTask orderInstanceTask);

    /**
     * 根据订单实例ID删除订单实例任务
     *
     * @param orderInstanceId 订单实例ID
     */
    void deleteByOrderInstanceId(Long orderInstanceId);
}
