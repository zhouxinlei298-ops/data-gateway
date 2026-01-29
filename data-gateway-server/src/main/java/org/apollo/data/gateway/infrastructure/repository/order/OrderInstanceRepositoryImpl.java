package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderInstance;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.infrastructure.mapper.OrderInstanceMapper;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.function.Function;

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

    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public OrderInstance getByOrderNo(String workflowDefinitionKey, String orderNo) {
        String orderInstanceCacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TENANT, RequestLocalContextHolder.getTenant(), workflowDefinitionKey, orderNo);
        Function<String, OrderInstance> loader = k -> baseMapper.selectOne(new LambdaQueryWrapper<OrderInstance>()
                .eq(OrderInstance::getWorkflowDefinitionKey, workflowDefinitionKey)
                .eq(OrderInstance::getOrderNo, orderNo).last("limit 1"));
        return generalCacheService.get(orderInstanceCacheId, loader);
    }
}
