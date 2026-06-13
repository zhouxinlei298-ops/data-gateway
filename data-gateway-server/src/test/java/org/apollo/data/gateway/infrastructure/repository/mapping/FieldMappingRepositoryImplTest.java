package org.apollo.data.gateway.infrastructure.repository.mapping;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.github.sparkzxl.cache.service.CacheService;
import org.apollo.data.gateway.domain.repository.mapping.ValueMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.mapper.ApiRequestFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.ApiResponseFieldMapper;
import org.apollo.data.gateway.infrastructure.mapper.DataMappingMapper;
import org.apollo.data.gateway.infrastructure.mapper.FieldMappingMapper;
import org.apollo.data.gateway.infrastructure.mapper.MappingRuleMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FieldMappingRepositoryImplTest {

    @Test
    void listByMappingIdLoadsResponseFieldsForResponseMapping() {
        FieldMappingRepositoryImpl repository = repository();
        FieldMappingMapper fieldMappingMapper = mock(FieldMappingMapper.class);
        DataMappingMapper dataMappingMapper = mock(DataMappingMapper.class);
        ApiResponseFieldMapper apiResponseFieldMapper = mock(ApiResponseFieldMapper.class);
        ApiRequestFieldMapper apiRequestFieldMapper = mock(ApiRequestFieldMapper.class);
        CacheService cacheService = cacheServiceWithoutHit();

        when(fieldMappingMapper.selectList(any(Wrapper.class))).thenReturn(List.of(new FieldMapping()
                .setMappingId(20L)
                .setSourceFieldId(100L)
                .setTargetFieldId(200L)));
        when(dataMappingMapper.selectById(20L)).thenReturn(new DataMapping()
                .setId(20L)
                .setMappingType(MappingTypeEnum.RESPONSE.getCode()));
        when(apiResponseFieldMapper.selectByIds(List.of(100L, 200L))).thenReturn(List.of(
                responseField(100L, "statusText", "/statusText"),
                responseField(200L, "status", "/status")));

        setRepositoryFields(repository, fieldMappingMapper, dataMappingMapper, apiRequestFieldMapper,
                apiResponseFieldMapper, cacheService);

        List<FieldMapping> fieldMappings = repository.listByMappingId(20L);

        assertThat(fieldMappings).singleElement().satisfies(fieldMapping -> {
            assertThat(fieldMapping.getSourceField().getId()).isEqualTo(100L);
            assertThat(fieldMapping.getSourceField().getFieldCode()).isEqualTo("statusText");
            assertThat(fieldMapping.getSourceField().getFieldPath()).isEqualTo("/statusText");
            assertThat(fieldMapping.getTargetField().getId()).isEqualTo(200L);
            assertThat(fieldMapping.getTargetField().getFieldCode()).isEqualTo("status");
            assertThat(fieldMapping.getTargetField().getFieldPath()).isEqualTo("/status");
        });
        verify(apiRequestFieldMapper, never()).selectByIds(any());
    }

    @Test
    void listByMappingIdLoadsRequestFieldsForRequestMapping() {
        FieldMappingRepositoryImpl repository = repository();
        FieldMappingMapper fieldMappingMapper = mock(FieldMappingMapper.class);
        DataMappingMapper dataMappingMapper = mock(DataMappingMapper.class);
        ApiResponseFieldMapper apiResponseFieldMapper = mock(ApiResponseFieldMapper.class);
        ApiRequestFieldMapper apiRequestFieldMapper = mock(ApiRequestFieldMapper.class);
        CacheService cacheService = cacheServiceWithoutHit();

        when(fieldMappingMapper.selectList(any(Wrapper.class))).thenReturn(List.of(new FieldMapping()
                .setMappingId(10L)
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)));
        when(dataMappingMapper.selectById(10L)).thenReturn(new DataMapping()
                .setId(10L)
                .setMappingType(MappingTypeEnum.REQUEST.getCode()));
        when(apiRequestFieldMapper.selectByIds(List.of(10L, 20L))).thenReturn(List.of(
                requestField(10L, "sourceStatus", "/sourceStatus"),
                requestField(20L, "targetStatus", "/targetStatus")));

        setRepositoryFields(repository, fieldMappingMapper, dataMappingMapper, apiRequestFieldMapper,
                apiResponseFieldMapper, cacheService);

        List<FieldMapping> fieldMappings = repository.listByMappingId(10L);

        assertThat(fieldMappings).singleElement().satisfies(fieldMapping -> {
            assertThat(fieldMapping.getSourceField().getFieldCode()).isEqualTo("sourceStatus");
            assertThat(fieldMapping.getTargetField().getFieldCode()).isEqualTo("targetStatus");
        });
        verify(apiResponseFieldMapper, never()).selectByIds(any());
    }

    private static FieldMappingRepositoryImpl repository() {
        return new FieldMappingRepositoryImpl();
    }

    @SuppressWarnings("unchecked")
    private static CacheService cacheServiceWithoutHit() {
        CacheService cacheService = mock(CacheService.class);
        when(cacheService.get(anyString(), any(Function.class)))
                .thenAnswer(invocation -> {
                    String key = invocation.getArgument(0);
                    Function<String, List<FieldMapping>> loader = invocation.getArgument(1);
                    return loader.apply(key);
                });
        return cacheService;
    }

    private static void setRepositoryFields(FieldMappingRepositoryImpl repository,
                                            FieldMappingMapper fieldMappingMapper,
                                            DataMappingMapper dataMappingMapper,
                                            ApiRequestFieldMapper apiRequestFieldMapper,
                                            ApiResponseFieldMapper apiResponseFieldMapper,
                                            CacheService cacheService) {
        ReflectionTestUtils.setField(repository, "baseMapper", fieldMappingMapper);
        ReflectionTestUtils.setField(repository, "dataMappingMapper", dataMappingMapper);
        ReflectionTestUtils.setField(repository, "apiRequestFieldMapper", apiRequestFieldMapper);
        ReflectionTestUtils.setField(repository, "apiResponseFieldMapper", apiResponseFieldMapper);
        ReflectionTestUtils.setField(repository, "cacheService", cacheService);
        ReflectionTestUtils.setField(repository, "valueMappingRepository", mock(ValueMappingRepository.class));
        ReflectionTestUtils.setField(repository, "mappingRuleMapper", mock(MappingRuleMapper.class));
    }

    private static ApiResponseField responseField(Long id, String fieldCode, String fieldPath) {
        return new ApiResponseField()
                .setId(id)
                .setFieldCode(fieldCode)
                .setFieldName(fieldCode)
                .setFieldType("STRING")
                .setFieldPath(fieldPath)
                .setRequired(false);
    }

    private static ApiRequestField requestField(Long id, String fieldCode, String fieldPath) {
        return new ApiRequestField()
                .setId(id)
                .setFieldCode(fieldCode)
                .setFieldName(fieldCode)
                .setFieldType("STRING")
                .setFieldPath(fieldPath)
                .setRequired(false);
    }
}
