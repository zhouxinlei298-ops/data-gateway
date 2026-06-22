package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

/**
 * <p>
 * 工作流上下文字段 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:46:56
 * @version 1.0
 */
@Mapper
public interface WorkflowContextFieldMapper extends BaseMapper<WorkflowContextField> {
}
