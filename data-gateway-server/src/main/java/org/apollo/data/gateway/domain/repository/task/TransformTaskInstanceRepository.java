package org.apollo.data.gateway.domain.repository.task;

import com.github.sparkzxl.mongodb.repository.BaseRepository;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;

/**
 * 数据转换任务实例 仓储类
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TransformTaskInstanceRepository extends BaseRepository<TransformTaskInstanceDocument> {

}
