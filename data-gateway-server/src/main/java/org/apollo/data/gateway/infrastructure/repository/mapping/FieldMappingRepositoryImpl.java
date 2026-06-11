package org.apollo.data.gateway.infrastructure.repository.mapping;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.FieldMappingMapper;
import org.apollo.data.gateway.infrastructure.mapper.MappingRuleMapper;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    private CacheService cacheService;
    @Autowired
    private ValueMappingRepository valueMappingRepository;
    @Autowired
    private MappingRuleMapper mappingRuleMapper;

    @Override
    public List<FieldMapping> listByMappingId(Long mappingId) {
        if (ObjectUtils.isEmpty(mappingId)) {
            return Lists.newArrayList();
        }
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING, RequestLocalContextHolder.getTenantId(), mappingId);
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
            List<ApiRequestField> requestFieldList = apiRequestFieldMapper.selectByIds(requestFieldIdList);
            Map<Long, ApiRequestField> requestFieldMap = requestFieldList.stream().collect(Collectors.toMap(ApiRequestField::getId, Function.identity(), (k1, k2) -> k2));
            fieldMappingList.forEach(fieldMapping -> {
                fieldMapping.setSourceField(requestFieldMap.get(fieldMapping.getSourceFieldId()));
                fieldMapping.setTargetField(requestFieldMap.get(fieldMapping.getTargetFieldId()));
            });
            // 加载字段映射关系上的值映射规则
            loadFieldValueMappings(fieldMappingList);
            loadReusableMappingRules(fieldMappingList);
            return fieldMappingList;
        };
        return cacheService.get(fieldMappingCacheId, loader);
    }

    @Override
    public void clearFieldMappingCache(Long mappingId) {
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING, RequestLocalContextHolder.getTenantId(), mappingId);
        if (cacheService.exists(fieldMappingCacheId)) {
            cacheService.del(fieldMappingCacheId);
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        String fieldMappingCacheId = StrUtil.format(CacheKeyDefinition.FIELD_MAPPING_TENANT, RequestLocalContextHolder.getTenantId());
        Set<String> keys = cacheService.keys(fieldMappingCacheId);
        if (CollectionUtils.isNotEmpty(keys)) {
            keys.forEach(k -> cacheService.del(k));
        }
        baseMapper.deleteByTenantId(tenantId);
    }

    /**
     * 加载 FieldMapping 上的值映射规则到 transient valueMapping 字段
     */
    private void loadFieldValueMappings(List<FieldMapping> fieldMappingList) {
        List<Long> valueMappingIds = fieldMappingList.stream()
                .map(FieldMapping::getValueMappingId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(valueMappingIds)) {
            return;
        }

        Map<Long, Map<String, String>> valueMappingCache = valueMappingIds.stream()
                .collect(Collectors.toMap(
                        Function.identity(),
                        valueMappingRepository::getValueMappingMap,
                        (k1, k2) -> k1
                ));

        fieldMappingList.forEach(fieldMapping -> {
            if (fieldMapping.getValueMappingId() != null) {
                fieldMapping.setValueMapping(valueMappingCache.get(fieldMapping.getValueMappingId()));
            }
        });
    }

    /**
     * 加载 FieldMapping 上关联的通用规则对象。
     */
    private void loadReusableMappingRules(List<FieldMapping> fieldMappingList) {
        List<Long> ruleIds = fieldMappingList.stream()
                .flatMap(fieldMapping -> Stream.of(
                        fieldMapping.getDefaultRuleId(),
                        fieldMapping.getConditionRuleId(),
                        fieldMapping.getComposeRuleId(),
                        fieldMapping.getTypeConversionRuleId()
                ))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(ruleIds)) {
            return;
        }

        Map<Long, MappingRule> ruleMap = mappingRuleMapper.selectByIds(ruleIds).stream()
                .collect(Collectors.toMap(MappingRule::getId, Function.identity(), (k1, k2) -> k2));
        fieldMappingList.forEach(fieldMapping -> {
            fieldMapping.setDefaultRule(ruleMap.get(fieldMapping.getDefaultRuleId()));
            fieldMapping.setConditionRule(ruleMap.get(fieldMapping.getConditionRuleId()));
            fieldMapping.setComposeRule(ruleMap.get(fieldMapping.getComposeRuleId()));
            fieldMapping.setTypeConversionRule(ruleMap.get(fieldMapping.getTypeConversionRuleId()));
        });
    }
}
