package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;

import java.util.List;
import java.util.Optional;

/**
 * 订单实例任务数据 仓储类
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
public interface OrderInstanceTaskDataRepository {

    /**
     * 根据任务实例ID查询订单实例任务数据
     */
    OrderInstanceTaskDataDocument getByTaskInstanceId(Long instanceId);

    /**
     * 根据ID查询
     */
    Optional<OrderInstanceTaskDataDocument> findById(Long id);

    /**
     * 批量保存
     */
    List<OrderInstanceTaskDataDocument> saveAll(List<OrderInstanceTaskDataDocument> dataList);
}
