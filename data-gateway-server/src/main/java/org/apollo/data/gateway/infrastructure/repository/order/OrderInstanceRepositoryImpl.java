package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.function.Function;

/**
 * 订单实例 MongoDB 仓储实现
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderInstanceRepositoryImpl implements OrderInstanceRepository {

    private final MongoTemplate mongoTemplate;
    private final GeneralCacheService generalCacheService;

    @Override
    public OrderInstanceDocument getByOrderNo(String orderNo) {
        String cacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TENANT,
                RequestLocalContextHolder.getTenant(), orderNo);
        Function<String, OrderInstanceDocument> loader = k -> {
            Query query = new Query(Criteria.where("orderNo").is(orderNo));
            return mongoTemplate.findOne(query, OrderInstanceDocument.class);
        };
        return generalCacheService.get(cacheId, loader);
    }

    @Override
    public void updateStatusById(OrderInstanceDocument orderInstance) {
        Long orderInstanceId = orderInstance.getId();
        ArgumentAssert.notNull(orderInstanceId, "订单实例ID不能为空");
        String workflowDefinitionKey = orderInstance.getWorkflowDefinitionKey();
        ArgumentAssert.notEmpty(workflowDefinitionKey, "订单实例工作流定义key不能为空");
        String orderNo = orderInstance.getOrderNo();
        ArgumentAssert.notEmpty(orderNo, "订单实例订单号不能为空");

        // 清除缓存
        String cacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TENANT,
                RequestLocalContextHolder.getTenant(), orderNo);
        generalCacheService.del(cacheId);

        // MongoDB 更新
        Query query = new Query(Criteria.where("id").is(orderInstanceId));
        Update update = new Update().set("orderStatus", orderInstance.getOrderStatus());
        mongoTemplate.updateFirst(query, update, OrderInstanceDocument.class);
    }

    @Override
    public boolean deleteOrderInstance(Long id) {
        OrderInstanceDocument orderInstance = findById(id).orElse(null);
        ArgumentAssert.notNull(orderInstance, "订单实例不存在");

        String cacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TENANT,
                RequestLocalContextHolder.getTenant(), orderInstance.getOrderNo());
        generalCacheService.del(cacheId);

        Query query = new Query(Criteria.where("id").is(id));
        return mongoTemplate.remove(query, OrderInstanceDocument.class).getDeletedCount() > 0;
    }

    @Override
    public Optional<OrderInstanceDocument> findById(Long id) {
        OrderInstanceDocument doc = mongoTemplate.findById(id, OrderInstanceDocument.class);
        return Optional.ofNullable(doc);
    }

    @Override
    public OrderInstanceDocument save(OrderInstanceDocument orderInstance) {
        return mongoTemplate.save(orderInstance);
    }
}
