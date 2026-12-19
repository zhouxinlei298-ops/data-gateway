package org.apollo.data.gateway.infrastructure.repository.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import org.apache.commons.collections4.CollectionUtils;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowTriggerMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * 工作流触发规则仓储实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Repository
public class WorkflowTriggerRepositoryImpl extends ServiceImpl<WorkflowTriggerMapper, WorkflowTrigger> implements WorkflowTriggerRepository {

    private final CacheService cacheService;

    public WorkflowTriggerRepositoryImpl(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public List<WorkflowTrigger> listByApiModel(String modelCode) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_TRIGGER_LIST, modelCode);
        Function<String, List<WorkflowTrigger>> loader = key -> baseMapper.selectList(
                new LambdaQueryWrapper<WorkflowTrigger>()
                        .eq(WorkflowTrigger::getStartModelCode, modelCode)
                        .eq(WorkflowTrigger::getTriggerType, "MODEL")
                        .eq(WorkflowTrigger::getStatus, Boolean.TRUE)
                        .orderByDesc(WorkflowTrigger::getPriority)
                        .orderByDesc(WorkflowTrigger::getUpdatedAt)
        );
        return cacheService.get(cacheKey, loader);
    }

    @Override
    public WorkflowTrigger getByWorkflowId(Long workflowId) {
        if (workflowId == null) {
            return null;
        }
        return baseMapper.selectOne(
                new LambdaQueryWrapper<WorkflowTrigger>()
                        .eq(WorkflowTrigger::getWorkflowId, workflowId)
                        .eq(WorkflowTrigger::getStatus, Boolean.TRUE)
                        .last("LIMIT 1")
        );
    }

    @Override
    public void deleteByWorkflowId(Long workflowId) {
        remove(new LambdaQueryWrapper<WorkflowTrigger>()
                .eq(WorkflowTrigger::getWorkflowId, workflowId));
    }

    @Override
    public void clearTriggerListCache() {
        Set<String> keys = cacheService.keys(CacheKeyDefinition.WORKFLOW_TRIGGER_LIST_ALL);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(cacheService::del);
        }
    }
}
