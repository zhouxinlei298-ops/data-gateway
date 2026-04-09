package org.apollo.data.gateway.domain.repository.task;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.phoenix.mongodb.repository.BaseRepository;

/**
 * 任务调用日志 仓储类
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskLogRepository extends BaseRepository<TransformTaskLogDocument> {

}
