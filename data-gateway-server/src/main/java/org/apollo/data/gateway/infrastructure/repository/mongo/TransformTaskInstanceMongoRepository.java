package org.apollo.data.gateway.infrastructure.repository.mongo;

import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import com.github.sparkzxl.mongodb.repository.BaseRepository;

/**
 * 数据转换任务实例 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface TransformTaskInstanceMongoRepository extends BaseRepository<TransformTaskInstanceDocument> {

}
