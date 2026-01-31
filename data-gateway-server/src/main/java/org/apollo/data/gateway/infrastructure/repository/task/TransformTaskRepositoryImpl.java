package org.apollo.data.gateway.infrastructure.repository.task;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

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

    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public TransformTask getByTaskId(String taskId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(TransformTask.class).eq(TransformTask::getTaskId, taskId).last("limit 1"));
    }

    @Override
    public List<TransformTask> listByAppIdAndModelCode(String appId, String modelCode) {
        String tenantId = RequestLocalContextHolder.getTenant();
        String transformTaskListCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST, tenantId, appId, modelCode);
        Function<String, List<TransformTask>> loader = k -> baseMapper.selectList(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, appId)
                .eq(TransformTask::getSourceModelCode, modelCode)
                .eq(TransformTask::getStatus, Boolean.TRUE));
        return generalCacheService.get(transformTaskListCacheId, loader, Duration.ofDays(2));
    }

    @Override
    public void clearTransformTaskListCache(String appId, String modelCode) {
        // 先查询获取 tenantId
        TransformTask task = baseMapper.selectOne(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, appId)
                .eq(TransformTask::getSourceModelCode, modelCode)
                .last("limit 1"));
        if (task != null) {
            String transformTaskListCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST, task.getTenantId(), appId, modelCode);
            if (generalCacheService.exists(transformTaskListCacheId)) {
                generalCacheService.del(transformTaskListCacheId);
            }
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        // 清除该租户的数据转换任务列表缓存
        String transformTaskCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST_TENANT, tenantId);
        Set<String> keys = generalCacheService.keys(transformTaskCacheId);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(key -> generalCacheService.del(key));
        }
        baseMapper.deleteByTenantId(tenantId);
    }
}
