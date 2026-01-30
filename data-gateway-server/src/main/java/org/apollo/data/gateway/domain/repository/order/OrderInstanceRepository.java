package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单实例 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
public interface OrderInstanceRepository extends IService<OrderInstance> {

    /**
     * 根据订单号查询订单实例
     *
     * @param workflowDefinitionKey 工作流定义key
     * @param orderNo               订单号
     * @return OrderInstance
     */
    OrderInstance getByOrderNo(String workflowDefinitionKey, String orderNo);

    /**
     * 更新订单实例状态
     *
     * @param orderInstance 订单实例
     */
    void updateStatusById(OrderInstance orderInstance);

    /**
     * 删除订单实例
     * @param id 订单实例ID
     * @return boolean
     */
    boolean deleteOrderInstance(Long id);
}
