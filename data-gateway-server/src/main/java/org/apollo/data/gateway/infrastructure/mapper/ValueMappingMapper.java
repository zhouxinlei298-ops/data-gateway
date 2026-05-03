package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;

/**
 * 值映射规则组 Mapper
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Mapper
public interface ValueMappingMapper extends BaseMapper<ValueMapping> {
}
