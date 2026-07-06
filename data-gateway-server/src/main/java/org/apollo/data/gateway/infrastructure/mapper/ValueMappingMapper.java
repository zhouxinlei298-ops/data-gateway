package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;

/**
 * <p>
 * 值映射规则组 Mapper
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-22 08:47:52
 */
@Mapper
public interface ValueMappingMapper extends BaseMapper<ValueMapping> {
}
