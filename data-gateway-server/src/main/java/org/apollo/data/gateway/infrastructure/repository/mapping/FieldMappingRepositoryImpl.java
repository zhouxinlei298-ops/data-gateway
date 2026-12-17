package org.apollo.data.gateway.infrastructure.repository.mapping;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.google.common.collect.Lists;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.cache.HotspotCacheTtl;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleBindingSlot;
import org.apollo.data.gateway.infrastructure.mapper.*;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Collection;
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
    private ApiResponseFieldMapper apiResponseFieldMapper;
    @Autowired
    private DataMappingMapper dataMappingMapper;
    @Autowired
    private CacheService cacheService;
    @Autowired
    private HotspotCacheTtl hotspotCacheTtl;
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
            loadMappingFields(mappingId, fieldMappingList);
            // 加载字段映射关系上的值映射规则
            loadFieldValueMappings(fieldMappingList);
            loadReusableMappingRules(fieldMappingList);
            return fieldMappingList;
        };
        // 性能优化 T4：热点 key 回填追加 7d±2h TTL 兜底；映射类维持单 key 读、Redis 单点真相（零不一致约束）
        return hotspotCacheTtl.get(cacheService, fieldMappingCacheId, loader);
    }

    private void loadMappingFields(Long mappingId, List<FieldMapping> fieldMappingList) {
        DataMapping dataMapping = dataMappingMapper.selectById(mappingId);
        if (dataMapping != null && MappingTypeEnum.RESPONSE.getCode().equals(dataMapping.getMappingType())) {
            loadResponseFields(fieldMappingList);
            return;
        }
        loadRequestFields(fieldMappingList);
    }

    private void loadRequestFields(List<FieldMapping> fieldMappingList) {
        List<Long> fieldIdList = collectFieldIds(fieldMappingList);
        if (CollectionUtils.isEmpty(fieldIdList)) {
            return;
        }
        List<ApiRequestField> requestFieldList = apiRequestFieldMapper.selectByIds(fieldIdList);
        Map<Long, ApiRequestField> requestFieldMap = requestFieldList.stream()
                .collect(Collectors.toMap(ApiRequestField::getId, Function.identity(), (k1, k2) -> k2));
        fieldMappingList.forEach(fieldMapping -> {
            fieldMapping.setSourceField(requestFieldMap.get(fieldMapping.getSourceFieldId()));
            fieldMapping.setTargetField(requestFieldMap.get(fieldMapping.getTargetFieldId()));
        });
    }

    private void loadResponseFields(List<FieldMapping> fieldMappingList) {
        List<Long> fieldIdList = collectFieldIds(fieldMappingList);
        if (CollectionUtils.isEmpty(fieldIdList)) {
            return;
        }
        List<ApiResponseField> responseFieldList = apiResponseFieldMapper.selectByIds(fieldIdList);
        Map<Long, ApiRequestField> responseFieldMap = responseFieldList.stream()
                .map(this::toRuntimeField)
                .collect(Collectors.toMap(ApiRequestField::getId, Function.identity(), (k1, k2) -> k2));
        fieldMappingList.forEach(fieldMapping -> {
            fieldMapping.setSourceField(responseFieldMap.get(fieldMapping.getSourceFieldId()));
            fieldMapping.setTargetField(responseFieldMap.get(fieldMapping.getTargetFieldId()));
        });
    }

    private List<Long> collectFieldIds(List<FieldMapping> fieldMappingList) {
        return fieldMappingList.stream()
                .flatMap(fieldMapping -> Stream.of(
                        fieldMapping.getSourceFieldId(),
                        fieldMapping.getTargetFieldId()
                ))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private ApiRequestField toRuntimeField(ApiResponseField responseField) {
        return new ApiRequestField()
                .setId(responseField.getId())
                .setTenantId(responseField.getTenantId())
                .setApiId(responseField.getApiId())
                .setModelDataId(responseField.getModelDataId())
                .setFieldCode(responseField.getFieldCode())
                .setFieldName(responseField.getFieldName())
                .setFieldType(responseField.getFieldType())
                .setFieldTypeName(responseField.getFieldTypeName())
                .setFieldPath(responseField.getFieldPath())
                .setDataFormat(responseField.getDataFormat())
                .setDataFormatName(responseField.getDataFormatName())
                .setRequired(responseField.getRequired())
                .setDescription(responseField.getDescription())
                .setVersion(responseField.getVersion())
                .setStatus(responseField.getStatus());
    }

    @Override
    public List<FieldMapping> listByMappingIds(Collection<Long> mappingIds) {
        if (CollectionUtils.isEmpty(mappingIds)) {
            return Lists.newArrayList();
        }
        List<FieldMapping> fieldMappingList = list(new LambdaQueryWrapper<FieldMapping>()
                .in(FieldMapping::getMappingId, mappingIds));
        if (fieldMappingList.isEmpty()) {
            return fieldMappingList;
        }
        // 与 listByMappingId 的缓存装配保持一致：按各映射的请求/响应类型装配字段实体、值映射与通用规则
        Map<Long, DataMapping> dataMappingMap = dataMappingMapper.selectByIds(mappingIds).stream()
                .collect(Collectors.toMap(DataMapping::getId, Function.identity(), (k1, k2) -> k2));
        Map<Long, List<FieldMapping>> fieldMappingGroupMap = fieldMappingList.stream()
                .filter(fieldMapping -> fieldMapping.getMappingId() != null)
                .collect(Collectors.groupingBy(FieldMapping::getMappingId));
        fieldMappingGroupMap.forEach((mappingId, groupFieldMappingList) -> {
            DataMapping dataMapping = dataMappingMap.get(mappingId);
            if (dataMapping != null && MappingTypeEnum.RESPONSE.getCode().equals(dataMapping.getMappingType())) {
                loadResponseFields(groupFieldMappingList);
            } else {
                loadRequestFields(groupFieldMappingList);
            }
            loadFieldValueMappings(groupFieldMappingList);
            loadReusableMappingRules(groupFieldMappingList);
        });
        return fieldMappingList;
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
                .flatMap(fieldMapping -> MappingRuleBindingSlot.list().stream()
                        .map(slot -> slot.ruleId(fieldMapping)))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (CollectionUtils.isEmpty(ruleIds)) {
            return;
        }

        Map<Long, MappingRule> ruleMap = mappingRuleMapper.selectByIds(ruleIds).stream()
                .collect(Collectors.toMap(MappingRule::getId, Function.identity(), (k1, k2) -> k2));
        fieldMappingList.forEach(fieldMapping -> {
            for (MappingRuleBindingSlot slot : MappingRuleBindingSlot.list()) {
                slot.setRule(fieldMapping, ruleMap.get(slot.ruleId(fieldMapping)));
            }
        });
    }
}
