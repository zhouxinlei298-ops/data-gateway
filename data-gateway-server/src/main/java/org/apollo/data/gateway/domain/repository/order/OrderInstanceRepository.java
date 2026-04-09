package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;

import java.util.Optional;

/**
 * 订单实例 仓储类
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
public interface OrderInstanceRepository {

    /**
     * 根据订单号查询订单实例
     *
     * @param orderNo 订单号
     * @return OrderInstanceDocument
     */
    OrderInstanceDocument getByOrderNo(String orderNo);

    /**
     * 更新订单实例状态
     *
     * @param orderInstance 订单实例
     */
    void updateStatusById(OrderInstanceDocument orderInstance);

    /**
     * 删除订单实例
     *
     * @param id 订单实例ID
     * @return boolean
     */
    boolean deleteOrderInstance(Long id);

    /**
     * 根据ID查询
     */
    Optional<OrderInstanceDocument> findById(Long id);

    /**
     * 保存
     */
    OrderInstanceDocument save(OrderInstanceDocument orderInstance);
}
