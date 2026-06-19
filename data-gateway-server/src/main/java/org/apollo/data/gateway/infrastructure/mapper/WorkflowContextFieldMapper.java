package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.workflow.WorkflowContextField;

/**
 * 工作流上下文字段 Mapper。
 *
 * @author zhouxinlei
 * @since 2026-06-19
 */
@Mapper
public interface WorkflowContextFieldMapper extends BaseMapper<WorkflowContextField> {
}
