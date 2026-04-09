package org.apollo.data.gateway.infrastructure.repository.order;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单实例任务 MongoDB 仓储实现
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderInstanceTaskRepositoryImpl implements OrderInstanceTaskRepository {

    private final MongoTemplate mongoTemplate;
    private final GeneralCacheService generalCacheService;
    private final OrderInstanceTaskDataRepository orderInstanceTaskDataRepository;

    @Override
    public OrderInstanceTaskDocument getByTaskCode(Long orderInstanceId, String taskCode) {
        String cacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT,
                RequestLocalContextHolder.getTenant(), orderInstanceId, taskCode);
        Function<String, OrderInstanceTaskDocument> loader = k -> {
            Query query = new Query(Criteria.where("orderInstanceId").is(orderInstanceId)
                    .and("taskCode").is(taskCode));
            return mongoTemplate.findOne(query, OrderInstanceTaskDocument.class);
        };
        return generalCacheService.get(cacheId, loader);
    }

    @Override
    public void updateTaskById(OrderInstanceTaskDocument orderInstanceTask) {
        Long orderInstanceId = orderInstanceTask.getOrderInstanceId();
        ArgumentAssert.notNull(orderInstanceId, "订单实例ID不能为空");
        String taskCode = orderInstanceTask.getTaskCode();
        ArgumentAssert.notEmpty(taskCode, "订单实例任务编码不能为空");

        String cacheId = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT,
                RequestLocalContextHolder.getTenant(), orderInstanceId, taskCode);
        generalCacheService.del(cacheId);

        mongoTemplate.save(orderInstanceTask);
    }

    @Override
    public void deleteByOrderInstanceId(Long orderInstanceId) {
        Query taskQuery = new Query(Criteria.where("orderInstanceId").is(orderInstanceId));
        List<OrderInstanceTaskDocument> taskList = mongoTemplate.find(taskQuery, OrderInstanceTaskDocument.class);
        if (CollectionUtils.isEmpty(taskList)) {
            return;
        }

        // 清除缓存
        String cachePattern = StrUtil.format(CacheKeyDefinition.ORDER_INSTANCE_TASK_TENANT_MATCH,
                RequestLocalContextHolder.getTenant(), orderInstanceId);
        Set<String> keys = generalCacheService.keys(cachePattern);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(key -> generalCacheService.del(key));
        }

        // 级联删除任务数据
        List<Long> taskIds = taskList.stream().map(OrderInstanceTaskDocument::getId).collect(Collectors.toList());
        Query taskDataQuery = new Query(Criteria.where("orderInstanceTaskId").in(taskIds));
        mongoTemplate.remove(taskDataQuery, OrderInstanceTaskDataDocument.class);

        // 删除任务
        mongoTemplate.remove(taskQuery, OrderInstanceTaskDocument.class);
    }

    @Override
    public Optional<OrderInstanceTaskDocument> findById(Long id) {
        return Optional.ofNullable(mongoTemplate.findById(id, OrderInstanceTaskDocument.class));
    }

    @Override
    public OrderInstanceTaskDocument save(OrderInstanceTaskDocument task) {
        return mongoTemplate.save(task);
    }

    @Override
    public List<OrderInstanceTaskDocument> saveAll(List<OrderInstanceTaskDocument> tasks) {
        return (List<OrderInstanceTaskDocument>) mongoTemplate.insertAll(tasks);
    }
}
