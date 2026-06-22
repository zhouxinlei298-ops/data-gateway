package org.apollo.data.gateway.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;

/**
 * <p>
 * 值映射项 Mapper
 * </p>
 * @author zhouxinlei
 * @since 2026-06-22 08:47:44
 * @version 1.0
 */
@Mapper
public interface ValueMappingItemMapper extends BaseMapper<ValueMappingItem> {
}
