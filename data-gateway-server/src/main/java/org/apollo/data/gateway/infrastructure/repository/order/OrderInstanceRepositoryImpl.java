package org.apollo.data.gateway.infrastructure.repository.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.mapper.OrderInstanceMapper;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 订单实例 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:15
 */
@Repository
public class OrderInstanceRepositoryImpl extends ServiceImpl<OrderInstanceMapper, OrderInstance> implements OrderInstanceRepository {


    @Override
    public OrderInstance getByOrderNo(String workflowDefinitionKey, String orderNo) {
        return baseMapper.selectOne(new LambdaQueryWrapper<OrderInstance>()
                .eq(OrderInstance::getWorkflowDefinitionKey, workflowDefinitionKey)
                .eq(OrderInstance::getOrderNo, orderNo).last("limit 1"));
    }
}
