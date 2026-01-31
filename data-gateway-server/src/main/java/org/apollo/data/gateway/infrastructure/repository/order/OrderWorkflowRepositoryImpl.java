package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.infrastructure.mapper.OrderWorkflowMapper;
import org.apollo.data.gateway.domain.repository.order.OrderWorkflowRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.gateway.common.entity.ApiData;
import org.phoenix.cache.redis.RedisOps;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.function.Function;

/**
 * <p>
 * 订单工作流 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-28 15:35:16
 */
@Repository
public class OrderWorkflowRepositoryImpl extends ServiceImpl<OrderWorkflowMapper, OrderWorkflow> implements OrderWorkflowRepository {

    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public OrderWorkflow getBySubjectModelCode(String modelCode) {
        String orderWorkflowCacheId = StrUtil.format(CacheKeyDefinition.ORDER_WORKFLOW_TENANT,
                RequestLocalContextHolder.getTenant(), modelCode);
        Function<String, OrderWorkflow> loader = k -> baseMapper.selectOne(
                new LambdaQueryWrapper<OrderWorkflow>()
                        .eq(OrderWorkflow::getSubjectModelCode, modelCode)
                        .last("limit 1"));
        return generalCacheService.get(orderWorkflowCacheId, loader);
    }

    @Override
    public void clearOrderWorkflowCache(String modelCode) {
        String orderWorkflowCacheId = StrUtil.format(CacheKeyDefinition.ORDER_WORKFLOW_TENANT,
                RequestLocalContextHolder.getTenant(), modelCode);
        generalCacheService.del(orderWorkflowCacheId);
    }
}
