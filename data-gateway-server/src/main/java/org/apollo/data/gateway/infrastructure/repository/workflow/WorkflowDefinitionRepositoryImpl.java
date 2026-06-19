package org.apollo.data.gateway.infrastructure.repository.workflow;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowDefinitionRepository;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;
import org.apollo.data.gateway.infrastructure.mapper.WorkflowDefinitionMapper;
import org.springframework.stereotype.Repository;

/**
 * 工作流定义仓储实现。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Repository
public class WorkflowDefinitionRepositoryImpl
        extends ServiceImpl<WorkflowDefinitionMapper, WorkflowDefinition>
        implements WorkflowDefinitionRepository {
}
