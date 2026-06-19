package org.apollo.data.gateway.infrastructure.repository.workflow;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowNodeRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowNode;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowNodeMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;

/**
 * 工作流节点仓储实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Repository
public class WorkflowNodeRepositoryImpl
        extends ServiceImpl<WorkflowNodeMapper, WorkflowNode>
        implements WorkflowNodeRepository {

    private final CacheService cacheService;

    public WorkflowNodeRepositoryImpl(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    @Override
    public WorkflowNode getByWorkflowIdAndNodeKey(Long workflowId, String nodeKey) {
        return listByWorkflowId(workflowId).stream()
                .filter(node -> nodeKey.equals(node.getNodeKey()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<WorkflowNode> listByWorkflowId(Long workflowId) {
        String tenantId = RequestLocalContextHolder.getTenantId();
        String cacheKey = StrUtil.format(CacheKeyDefinition.WORKFLOW_NODE_LIST, tenantId, workflowId);
        Function<String, List<WorkflowNode>> loader = key -> baseMapper.selectList(
                new LambdaQueryWrapper<WorkflowNode>()
                        .eq(WorkflowNode::getWorkflowId, workflowId)
                        .eq(WorkflowNode::getStatus, Boolean.TRUE)
                        .orderByAsc(WorkflowNode::getSort)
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
