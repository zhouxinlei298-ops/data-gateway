package org.apollo.data.gateway.infrastructure.repository.mapping;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.FieldMappingMapper;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * <p>
 * 字段映射关系表 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class FieldMappingRepositoryImpl extends ServiceImpl<FieldMappingMapper, FieldMapping> implements FieldMappingRepository {

    @Autowired
    private ApiRequestFieldMapper apiRequestFieldMapper;
    @Autowired
    private GeneralCacheService generalCacheService;

    @Override
    public List<FieldMapping> listByMappingId(Long mappingId) {
        if (ObjectUtils.isEmpty(mappingId)) {
            return Lists.newArrayList();
        }
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING, RequestLocalContextHolder.getTenant(), mappingId);
        Function<String, List<FieldMapping>> loader = k -> {
            LambdaQueryWrapper<FieldMapping> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(FieldMapping::getMappingId, mappingId);
            List<FieldMapping> fieldMappingList = baseMapper.selectList(queryWrapper);
            if (fieldMappingList.isEmpty()) {
                return Lists.newArrayList();
            }
            List<Long> requestFieldIdList = fieldMappingList.stream()
                    .flatMap(fieldMapping -> Stream.of(
                            fieldMapping.getSourceFieldId(),
                            fieldMapping.getTargetFieldId()
                    ))
                    .collect(Collectors.toList());
            List<ApiRequestField> requestFieldList = apiRequestFieldMapper.selectBatchIds(requestFieldIdList);
            Map<Long, ApiRequestField> requestFieldMap = requestFieldList.stream().collect(Collectors.toMap(ApiRequestField::getId, Function.identity(), (k1, k2) -> k2));
            fieldMappingList.forEach(fieldMapping -> {
                fieldMapping.setSourceField(requestFieldMap.get(fieldMapping.getSourceFieldId()));
                fieldMapping.setTargetField(requestFieldMap.get(fieldMapping.getTargetFieldId()));
            });
            return fieldMappingList;
        };
        return generalCacheService.get(fieldMappingCacheId, loader, Duration.ofDays(2));
    }

    @Override
    public void clearFieldMappingCache(Long mappingId) {
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING, RequestLocalContextHolder.getTenant(), mappingId);
        if (generalCacheService.exists(fieldMappingCacheId)) {
            generalCacheService.del(fieldMappingCacheId);
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING_TENANT, RequestLocalContextHolder.getTenant());
        Set<String> keys = generalCacheService.keys(fieldMappingCacheId);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(k -> generalCacheService.del(k));
        }
        baseMapper.deleteByTenantId(tenantId);
    }
}
