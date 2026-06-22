package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowDefinition;

/**
 * <p>
 * 工作流定义 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:47:03
 * @version 1.0
 */
@Mapper
public interface WorkflowDefinitionMapper extends BaseMapper<WorkflowDefinition> {
}
