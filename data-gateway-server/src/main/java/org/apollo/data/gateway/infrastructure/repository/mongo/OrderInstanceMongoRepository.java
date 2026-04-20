package org.apollo.data.gateway.infrastructure.repository.mongo;

import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceDocument;
import com.github.sparkzxl.mongodb.repository.BaseRepository;

import java.util.Optional;

/**
 * 订单实例 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface OrderInstanceMongoRepository extends BaseRepository<OrderInstanceDocument> {

    Optional<OrderInstanceDocument> findByTenantIdAndOrderNo(String tenantId, String orderNo);
}
