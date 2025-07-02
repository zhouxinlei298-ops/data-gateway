package org.apollo.data.gateway.infrastructure.mapper;

import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * <p>
 * API请求头定义 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Mapper
public interface EnvironmentVariableMapper extends BaseMapper<EnvironmentVariable> {

}
