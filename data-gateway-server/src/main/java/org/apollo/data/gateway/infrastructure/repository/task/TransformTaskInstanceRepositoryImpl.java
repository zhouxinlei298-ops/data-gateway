package org.apollo.data.gateway.infrastructure.repository.task;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.task.TransformTaskInstanceRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskInstanceMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 数据转换任务实例 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class TransformTaskInstanceRepositoryImpl extends ServiceImpl<TransformTaskInstanceMapper, TransformTaskInstance> implements TransformTaskInstanceRepository {

}
