package org.apollo.data.gateway.infrastructure.repository.task;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 数据转换任务表 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class TransformTaskRepositoryImpl extends ServiceImpl<TransformTaskMapper, TransformTask> implements TransformTaskRepository {

}
