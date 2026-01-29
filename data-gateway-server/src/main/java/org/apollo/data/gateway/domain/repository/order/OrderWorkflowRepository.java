package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单工作流 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderWorkflowRepository extends IService<OrderWorkflow> {

    /**
     * 根据任务编码查询订单工作流
     *
     * @param taskCode 任务编码
     * @return OrderWorkflow
     */
    OrderWorkflow getByTaskCode(String taskCode);
}
