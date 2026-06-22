package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTaskNode;

/**
 * <p>
 * 工作流任务节点 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:47:20
 * @version 1.0
 */
@Mapper
public interface WorkflowTaskNodeMapper extends BaseMapper<WorkflowTaskNode> {
}
