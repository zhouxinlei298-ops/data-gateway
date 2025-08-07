package org.apollo.data.gateway.infrastructure.repository.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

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

    @Override
    public TransformTask getByTaskId(String taskId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(TransformTask.class).eq(TransformTask::getTaskId, taskId).last("limit 1"));
    }

    @Override
    public List<TransformTask> listByAppIdAndModelCode(String appId, String modelCode) {
        return baseMapper.selectList(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, appId)
                .eq(TransformTask::getSourceModelCode, modelCode)
                .eq(TransformTask::getStatus, Boolean.TRUE).last("limit 1"));
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
