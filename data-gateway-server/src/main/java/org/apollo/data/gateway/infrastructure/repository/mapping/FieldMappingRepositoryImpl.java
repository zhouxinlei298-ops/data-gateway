package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.FieldMappingMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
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

    @Override
    public List<FieldMapping> listByMappingId(Long mappingId) {
        if (ObjectUtils.isEmpty(mappingId)) {
            return Lists.newArrayList();
        }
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
            fieldMapping.setSourceRequestField(requestFieldMap.get(fieldMapping.getSourceFieldId()));
            fieldMapping.setTargetRequestField(requestFieldMap.get(fieldMapping.getTargetFieldId()));
        });
        return fieldMappingList;
    }
}
