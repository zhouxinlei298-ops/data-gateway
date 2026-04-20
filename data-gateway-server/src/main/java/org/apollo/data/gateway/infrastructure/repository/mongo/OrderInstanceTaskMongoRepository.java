package org.apollo.data.gateway.infrastructure.repository.mongo;

import org.apollo.data.gateway.infrastructure.entity.mongo.OrderInstanceTaskDocument;
import com.github.sparkzxl.mongodb.repository.BaseRepository;

import java.util.Optional;

/**
 * 订单实例任务 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface OrderInstanceTaskMongoRepository extends BaseRepository<OrderInstanceTaskDocument> {

    Optional<OrderInstanceTaskDocument> findByTenantIdAndOrderInstanceIdAndTaskCode(String tenantId, Long orderInstanceId, String taskCode);
}
