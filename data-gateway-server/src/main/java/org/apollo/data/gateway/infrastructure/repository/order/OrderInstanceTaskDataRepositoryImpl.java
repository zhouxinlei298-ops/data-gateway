package org.apollo.data.gateway.infrastructure.repository.order;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.repository.order.OrderInstanceTaskDataRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDataDocument;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 订单实例任务数据 MongoDB 仓储实现
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderInstanceTaskDataRepositoryImpl implements OrderInstanceTaskDataRepository {

    private final MongoTemplate mongoTemplate;

    @Override
    public OrderInstanceTaskDataDocument getByTaskInstanceId(Long instanceId) {
        Query query = new Query(Criteria.where("taskInstanceId").is(instanceId));
        return mongoTemplate.findOne(query, OrderInstanceTaskDataDocument.class);
    }

    @Override
    public Optional<OrderInstanceTaskDataDocument> findById(Long id) {
        return Optional.ofNullable(mongoTemplate.findById(id, OrderInstanceTaskDataDocument.class));
    }

    @Override
    public List<OrderInstanceTaskDataDocument> saveAll(List<OrderInstanceTaskDataDocument> dataList) {
        return (List<OrderInstanceTaskDataDocument>) mongoTemplate.insertAll(dataList);
    }
}
