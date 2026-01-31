package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.apollo.data.gateway.infrastructure.entity.order.OrderModelMatch;
import org.apollo.data.gateway.infrastructure.entity.order.OrderWorkflow;
import org.apollo.data.gateway.infrastructure.mapper.OrderModelMatchMapper;
import org.apollo.data.gateway.domain.repository.order.OrderModelMatchRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.function.Function;

/**
 * <p>
 * 订单模型匹配 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-01-30 15:54:53
 */
@Repository
public class OrderModelMatchRepositoryImpl extends ServiceImpl<OrderModelMatchMapper, OrderModelMatch> implements OrderModelMatchRepository {

    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public OrderModelMatch getByModelCode(String modelCode) {
        String orderModelMatchCacheId = StrUtil.format(CacheKeyDefinition.ORDER_MODEL_MATCH,
                RequestLocalContextHolder.getTenant(), modelCode);
        Function<String, OrderModelMatch> loader = k -> baseMapper.selectOne(
                new LambdaQueryWrapper<OrderModelMatch>()
                        .eq(OrderModelMatch::getModelCode, modelCode)
                        .last("limit 1"));
        return generalCacheService.get(orderModelMatchCacheId, loader);
    }

    @Override
    public void clearOrderModelMatchCache(String modelCode) {
        String orderModelMatchCacheId = StrUtil.format(CacheKeyDefinition.ORDER_MODEL_MATCH,
                RequestLocalContextHolder.getTenant(), modelCode);
        generalCacheService.del(orderModelMatchCacheId);
    }
}
