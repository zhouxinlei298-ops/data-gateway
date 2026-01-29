package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflowTask;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 订单工作流任务 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderWorkflowTaskRepository extends IService<OrderWorkflowTask> {

    /**
     * 根据订单工作流ID查询订单工作流任务列表
     *
     * @param orderWorkflowId 订单工作流ID
     * @return List<OrderWorkflowTask>
     */
    List<OrderWorkflowTask> listByOrderWorkflowId(Long orderWorkflowId);
}
