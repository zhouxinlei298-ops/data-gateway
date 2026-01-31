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
     * 根据主模型编码查询订单工作流
     *
     * @param modelCode 模型编码
     * @return OrderWorkflow
     */
    OrderWorkflow getBySubjectModelCode(String modelCode);

    /**
     * 清除订单工作流缓存
     *
     * @param modelCode 模型编码
     */
    void clearOrderWorkflowCache(String modelCode);
}
