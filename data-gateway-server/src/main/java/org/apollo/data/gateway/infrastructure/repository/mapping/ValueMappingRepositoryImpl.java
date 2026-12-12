package org.apollo.data.gateway.infrastructure.repository.mapping;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.ValueMappingItem;
import org.apollo.data.gateway.infrastructure.framework.cache.HotspotCacheTtl;
import org.apollo.data.gateway.infrastructure.mapper.ValueMappingItemMapper;
import org.apollo.data.gateway.infrastructure.mapper.ValueMappingMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 值映射规则组 仓储实现
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Repository
public class ValueMappingRepositoryImpl extends ServiceImpl<ValueMappingMapper, ValueMapping> implements ValueMappingRepository {

    @Autowired
    private ValueMappingItemMapper valueMappingItemMapper;
    @Autowired
    private CacheService cacheService;
    @Autowired
    private HotspotCacheTtl hotspotCacheTtl;

    @Override
    public ValueMapping getByCode(String mappingCode) {
        LambdaQueryWrapper<ValueMapping> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ValueMapping::getMappingCode, mappingCode);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public Map<String, String> getValueMappingMap(Long valueMappingId) {
        if (ObjectUtils.isEmpty(valueMappingId)) {
            return Collections.emptyMap();
        }
        String cacheKey = StrUtil.format(CacheKeyDefinition.VALUE_MAPPING,
                RequestLocalContextHolder.getTenantId(), valueMappingId);

        Function<String, Map<String, String>> loader = k -> {
            LambdaQueryWrapper<ValueMappingItem> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ValueMappingItem::getValueMappingId, valueMappingId);
            wrapper.orderByAsc(ValueMappingItem::getSort);
            return valueMappingItemMapper.selectList(wrapper).stream()
                    .collect(Collectors.toMap(
                            ValueMappingItem::getSourceValue,
                            ValueMappingItem::getTargetValue,
                            (oldVal, newVal) -> newVal
                    ));
        };

        // 性能优化 T4：热点 key 回填追加 7d±2h TTL 兜底；映射类维持单 key 读、Redis 单点真相（零不一致约束）
        return hotspotCacheTtl.get(cacheService, cacheKey, loader);
    }

    @Override
    public void clearValueMappingCache(Long valueMappingId) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.VALUE_MAPPING,
                RequestLocalContextHolder.getTenantId(), valueMappingId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }
}
