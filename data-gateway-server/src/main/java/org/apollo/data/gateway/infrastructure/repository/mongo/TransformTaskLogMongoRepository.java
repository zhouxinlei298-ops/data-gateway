package org.apollo.data.gateway.infrastructure.repository.mongo;

import com.github.sparkzxl.mongodb.repository.BaseRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;

/**
 * 任务调用日志 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface TransformTaskLogMongoRepository extends BaseRepository<TransformTaskLogDocument> {

}
