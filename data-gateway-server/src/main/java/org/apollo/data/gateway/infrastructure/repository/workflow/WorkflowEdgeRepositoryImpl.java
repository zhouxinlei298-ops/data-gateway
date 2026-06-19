package org.apollo.data.gateway.infrastructure.repository.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowEdgeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowEdgeMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;

/**
 * 工作流节点连线仓储实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Repository
public class WorkflowEdgeRepositoryImpl
        extends ServiceImpl<WorkflowEdgeMapper, WorkflowEdge>
        implements WorkflowEdgeRepository {

    private final CacheService cacheService;

    public WorkflowEdgeRepositoryImpl(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public List<WorkflowEdge> listByWorkflowId(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_EDGE_LIST, tenantId, workflowId);
        Function<String, List<WorkflowEdge>> loader = key -> baseMapper.selectList(
                new LambdaQueryWrapper<WorkflowEdge>()
                        .eq(WorkflowEdge::getWorkflowId, workflowId)
                        .eq(WorkflowEdge::getStatus, Boolean.TRUE)
        );
        return cacheService.get(cacheKey, loader);
    }

    @Override
    public void clearListCache(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_EDGE_LIST, tenantId, workflowId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }
}
