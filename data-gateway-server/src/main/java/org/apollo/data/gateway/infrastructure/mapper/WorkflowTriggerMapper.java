package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowTrigger;

/**
 * 工作流触发规则 Mapper。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowTriggerMapper extends BaseMapper<WorkflowTrigger> {
}
