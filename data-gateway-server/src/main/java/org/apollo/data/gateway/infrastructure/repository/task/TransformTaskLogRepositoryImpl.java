package org.apollo.data.gateway.infrastructure.repository.task;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.task.TransformTaskLogRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskLog;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskLogMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 任务调用日志 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class TransformTaskLogRepositoryImpl extends ServiceImpl<TransformTaskLogMapper, TransformTaskLog> implements TransformTaskLogRepository {

}
