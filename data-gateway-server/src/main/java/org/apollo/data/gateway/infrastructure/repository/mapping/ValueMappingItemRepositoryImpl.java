package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingItemRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.apollo.data.gateway.infrastructure.mapper.ValueMappingItemMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 值映射项 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Repository
public class ValueMappingItemRepositoryImpl extends ServiceImpl<ValueMappingItemMapper, ValueMappingItem> implements ValueMappingItemRepository {
}
