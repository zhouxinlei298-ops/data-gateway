package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;

import java.util.List;
import java.util.Optional;

/**
 * 订单实例任务 仓储类
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
public interface OrderInstanceTaskRepository {

    /**
     * 根据订单实例ID和任务编码查询订单实例任务
     */
    OrderInstanceTaskDocument getByTaskCode(Long orderInstanceId, String taskCode);

    /**
     * 更新订单实例任务
     */
    void updateTaskById(OrderInstanceTaskDocument orderInstanceTask);

    /**
     * 根据订单实例ID删除订单实例任务（级联删除任务数据）
     */
    void deleteByOrderInstanceId(Long orderInstanceId);

    /**
     * 根据ID查询
     */
    Optional<OrderInstanceTaskDocument> findById(Long id);

    /**
     * 保存
     */
    OrderInstanceTaskDocument save(OrderInstanceTaskDocument task);

    /**
     * 批量保存
     */
    List<OrderInstanceTaskDocument> saveAll(List<OrderInstanceTaskDocument> tasks);
}
