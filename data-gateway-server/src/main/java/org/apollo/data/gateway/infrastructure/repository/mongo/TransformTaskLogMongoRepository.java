package org.apollo.data.gateway.infrastructure.repository.mongo;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import com.github.sparkzxl.mongodb.repository.BaseRepository;

/**
 * 任务调用日志 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface TransformTaskLogMongoRepository extends BaseRepository<TransformTaskLogDocument> {

}
