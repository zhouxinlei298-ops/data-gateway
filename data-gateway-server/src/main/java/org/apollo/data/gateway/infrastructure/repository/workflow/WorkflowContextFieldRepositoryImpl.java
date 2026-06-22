package org.apollo.data.gateway.infrastructure.repository.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowContextFieldRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowContextFieldMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;

/**
 * <p>
 * 工作流上下文字段仓储实现
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:46:40
 * @version 1.0
 */
@Repository
public class WorkflowContextFieldRepositoryImpl extends ServiceImpl<WorkflowContextFieldMapper, WorkflowContextField> implements WorkflowContextFieldRepository {

    private final CacheService cacheService;

    public WorkflowContextFieldRepositoryImpl(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public List<WorkflowContextField> listByWorkflowId(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_CONTEXT_FIELD_LIST, tenantId, workflowId);
        Function<String, List<WorkflowContextField>> loader = key -> baseMapper.selectList(
                new LambdaQueryWrapper<WorkflowContextField>()
                        .eq(WorkflowContextField::getWorkflowId, workflowId)
                        .eq(WorkflowContextField::getStatus, Boolean.TRUE)
                        .orderByAsc(WorkflowContextField::getSort)
        );
        return cacheService.get(cacheKey, loader);
    }

    @Override
    public void clearListCache(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_CONTEXT_FIELD_LIST, tenantId, workflowId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }
}
