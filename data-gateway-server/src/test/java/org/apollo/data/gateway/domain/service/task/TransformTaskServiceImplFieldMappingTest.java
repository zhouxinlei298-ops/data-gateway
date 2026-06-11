package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransformTaskServiceImplFieldMappingTest {

    @Test
    void saveCopiesMappingConfigFromTaskFieldMappingToFieldMapping() {
        ServiceFixture fixture = fixture();

        TaskFieldMappingDTO fieldMappingDTO = fieldMappingDTO();
        TransformTaskSaveDTO saveDTO = new TransformTaskSaveDTO()
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(false)
                .setRequestFieldMappingList(List.of(fieldMappingDTO))
                .setStatus(true)
                .setMaxRetries(3);

        fixture.service.save(saveDTO);

        assertSavedFieldMappingConfig(fixture.fieldMappingRepository);
    }

    @Test
    void updateCopiesMappingConfigFromTaskFieldMappingToFieldMapping() {
        ServiceFixture fixture = fixture();
        when(fixture.transformTaskRepository.getById(1L)).thenReturn(new TransformTask()
                .setId(1L)
                .setSourceAppId("source-app")
                .setSourceModelCode("USER"));
        when(fixture.transformTaskRepository.update(any(), any())).thenReturn(true);

        TransformTaskUpdateDTO updateDTO = new TransformTaskUpdateDTO()
                .setId(1L)
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(false)
                .setRequestFieldMappingList(List.of(fieldMappingDTO()))
                .setStatus(true)
                .setMaxRetries(3);

        fixture.service.updateById(updateDTO);

        assertSavedFieldMappingConfig(fixture.fieldMappingRepository);
    }

    private static ServiceFixture fixture() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApiModelRepository apiModelRepository = mock(ApiModelRepository.class);
        TransformTaskServiceImpl service = new TransformTaskServiceImpl(
                transformTaskRepository,
                dataMappingRepository,
                fieldMappingRepository,
                apiRequestFieldRepository,
                apiRepository,
                applicationRepository,
                apiModelRepository
        );

        when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app")
                .setAppType("source-type")
                .setAppName("Source"));
        when(applicationRepository.getByAppId("target-app")).thenReturn(new Application()
                .setAppId("target-app")
                .setAppType("target-type")
                .setAppName("Target"));
        when(apiRepository.countApiByModelCode("source-app", "USER")).thenReturn(1L);
        when(apiRepository.countApiByModelCode("target-app", "USER")).thenReturn(1L);
        when(apiModelRepository.getByCode("source-type", "USER")).thenReturn(new ApiModelInfo()
                .setCode("USER")
                .setName("用户"));
        when(dataMappingRepository.saveBatch(any(Collection.class))).thenReturn(true);
        when(fieldMappingRepository.saveBatch(any(Collection.class))).thenReturn(true);
        when(transformTaskRepository.save(any())).thenReturn(true);
        return new ServiceFixture(service, transformTaskRepository, fieldMappingRepository);
    }

    private static TaskFieldMappingDTO fieldMappingDTO() {
        return new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("VALUE_MAPPING")
                .setStaticValue("ERP")
                .setTransformExpr("{\"pluginMappingEnabled\":true}")
                .setValueMappingId(99L)
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);
    }

    private static void assertSavedFieldMappingConfig(FieldMappingRepository fieldMappingRepository) {
        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("VALUE_MAPPING");
                    assertThat(fieldMapping.getStaticValue()).isEqualTo("ERP");
                    assertThat(fieldMapping.getTransformExpr()).isEqualTo("{\"pluginMappingEnabled\":true}");
                    assertThat(fieldMapping.getValueMappingId()).isEqualTo(99L);
                    assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(101L);
                    assertThat(fieldMapping.getConditionRuleId()).isEqualTo(102L);
                    assertThat(fieldMapping.getComposeRuleId()).isEqualTo(103L);
                    assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                });
    }

    private record ServiceFixture(TransformTaskServiceImpl service,
                                  TransformTaskRepository transformTaskRepository,
                                  FieldMappingRepository fieldMappingRepository) {
    }
}
