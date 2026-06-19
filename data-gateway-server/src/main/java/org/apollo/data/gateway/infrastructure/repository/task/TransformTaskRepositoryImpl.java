package org.apollo.data.gateway.infrastructure.repository.task;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.mapper.TransformTaskMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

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
    private CacheService cacheService;

    @Override
    public TransformTask getByTaskId(String taskId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<>(TransformTask.class).eq(TransformTask::getTaskId, taskId).last("limit 1"));
    }

    @Override
    public List<TransformTask> listByAppIdAndModelCode(String appId, String modelCode) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String transformTaskListCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST, tenantId, appId, modelCode);
        Function<String, List<TransformTask>> loader = k -> baseMapper.selectList(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, appId)
                .eq(TransformTask::getSourceModelCode, modelCode)
                .eq(TransformTask::getStatus, Boolean.TRUE));
        return cacheService.get(transformTaskListCacheId, loader);
    }

    @Override
    public List<TransformTask> listByModelCode(String modelCode) {
        return baseMapper.selectList(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceModelCode, modelCode)
                .eq(TransformTask::getStatus, Boolean.TRUE));
    }

    @Override
    public void clearTransformTaskListCache(String appId, String modelCode) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        if (StringUtils.isNotBlank(tenantId)) {
            clearTransformTaskListCache(tenantId, appId, modelCode);
        }
        TransformTask task = baseMapper.selectOne(new LambdaQueryWrapper<TransformTask>()
                .eq(TransformTask::getSourceAppId, appId)
                .eq(TransformTask::getSourceModelCode, modelCode)
                .last("limit 1"));
        if (task != null) {
            clearTransformTaskListCache(task.getTenantId(), appId, modelCode);
        }
    }

    private void clearTransformTaskListCache(String tenantId, String appId, String modelCode) {
        String transformTaskListCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST, tenantId, appId, modelCode);
        if (cacheService.exists(transformTaskListCacheId)) {
            cacheService.del(transformTaskListCacheId);
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        // 清除该租户的数据转换任务列表缓存
        String transformTaskCacheId = StrUtil.format(CacheKeyDefinition.TRANSFORM_TASK_LIST_TENANT, tenantId);
        Set<String> keys = cacheService.keys(transformTaskCacheId);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(key -> cacheService.del(key));
        }
        baseMapper.deleteByTenantId(tenantId);
    }
}
