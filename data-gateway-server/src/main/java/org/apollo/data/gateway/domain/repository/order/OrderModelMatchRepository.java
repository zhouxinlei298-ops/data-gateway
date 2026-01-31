package org.apollo.data.gateway.domain.repository.order;

import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 订单模型匹配 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
public interface OrderModelMatchRepository extends IService<OrderModelMatch> {

    /**
     * 根据模型编码查询订单模型匹配数据
     *
     * @param modelCode 模型编码
     * @return OrderModelMatch
     */
    OrderModelMatch getByModelCode(String modelCode);

    /**
     * 清除订单模型匹配缓存
     *
     * @param modelCode 模型编码
     */
    void clearOrderModelMatchCache(String modelCode);
}
