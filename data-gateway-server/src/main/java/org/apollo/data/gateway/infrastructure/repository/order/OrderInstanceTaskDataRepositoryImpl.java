package org.apollo.data.gateway.infrastructure.repository.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstanceTaskData;
import org.apollo.data.gateway.infrastructure.mapper.OrderInstanceTaskDataMapper;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 订单实例任务数据 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-29 10:25:06
 */
@Repository
public class OrderInstanceTaskDataRepositoryImpl extends ServiceImpl<OrderInstanceTaskDataMapper, OrderInstanceTaskData> implements OrderInstanceTaskDataRepository {

    @Override
    public OrderInstanceTaskData getByTaskInstanceId(Long instanceId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<OrderInstanceTaskData>()
                .eq(OrderInstanceTaskData::getTaskInstanceId, instanceId).last("limit 1"));
    }
}
