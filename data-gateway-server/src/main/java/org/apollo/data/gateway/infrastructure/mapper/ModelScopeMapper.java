package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.api.ModelScope;

/**
 * <p>
 * 模型租户范围 Mapper 接口
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-03 09:20:31
 */
@Mapper
public interface ModelScopeMapper extends BaseMapper<ModelScope> {

}
