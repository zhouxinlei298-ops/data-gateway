package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;

/**
 * 值映射项 Mapper
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Mapper
public interface ValueMappingItemMapper extends BaseMapper<ValueMappingItem> {
}
