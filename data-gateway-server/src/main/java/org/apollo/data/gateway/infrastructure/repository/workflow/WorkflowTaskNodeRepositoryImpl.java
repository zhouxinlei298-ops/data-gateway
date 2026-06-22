package org.apollo.data.gateway.infrastructure.repository.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowTaskNodeMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;

/**
 * 工作流任务节点仓储实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Repository
public class WorkflowTaskNodeRepositoryImpl extends ServiceImpl<WorkflowTaskNodeMapper, WorkflowTaskNode> implements WorkflowTaskNodeRepository {

    private final CacheService cacheService;

    public WorkflowTaskNodeRepositoryImpl(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public WorkflowTaskNode getByWorkflowIdAndNodeKey(Long workflowId, String nodeKey) {
        return listByWorkflowId(workflowId).stream()
                .filter(node -> nodeKey.equals(node.getNodeKey()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<WorkflowTaskNode> listByWorkflowId(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_NODE_LIST, tenantId, workflowId);
        Function<String, List<WorkflowTaskNode>> loader = key -> baseMapper.selectList(
                new LambdaQueryWrapper<WorkflowTaskNode>()
                        .eq(WorkflowTaskNode::getWorkflowId, workflowId)
                        .eq(WorkflowTaskNode::getStatus, Boolean.TRUE)
                        .orderByAsc(WorkflowTaskNode::getSort)
        );
        return cacheService.get(cacheKey, loader);
    }

    @Override
    public void clearListCache(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_NODE_LIST, tenantId, workflowId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }
}
