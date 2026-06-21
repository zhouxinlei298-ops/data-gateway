package org.apollo.data.gateway.infrastructure.repository.mongo;

import com.github.sparkzxl.mongodb.repository.BaseRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;

/**
 * 数据转换任务实例 MongoDB Repository
 *
 * @author zhouxinlei
 * @since 2026-04-09
 */
public interface TransformTaskInstanceMongoRepository extends BaseRepository<TransformTaskInstanceDocument> {

}
