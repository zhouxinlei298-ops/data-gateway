package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

/**
 * <p>
 * 工作流触发规则 Mapper
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-22 08:47:28
 */
@Mapper
public interface WorkflowTriggerMapper extends BaseMapper<WorkflowTrigger> {
}
