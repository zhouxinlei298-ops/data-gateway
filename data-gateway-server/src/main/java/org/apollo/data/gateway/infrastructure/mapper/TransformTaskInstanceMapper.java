package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTaskInstance;

/**
 * <p>
 * 数据转换任务实例 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Mapper
public interface TransformTaskInstanceMapper extends BaseMapper<TransformTaskInstance> {

}
