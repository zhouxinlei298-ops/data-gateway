package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowEdge;

/**
 * <p>
 * 工作流任务节点连线 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:47:11
 * @version 1.0
 */
@Mapper
public interface WorkflowEdgeMapper extends BaseMapper<WorkflowEdge> {
}
