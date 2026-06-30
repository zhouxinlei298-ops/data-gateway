package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskSaveDTO;
import org.apollo.data.gateway.domain.model.dto.task.TransformTaskUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskVO;
import org.apollo.data.gateway.domain.repository.api.ApiModelRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.model.vo.task.TransformTaskExportVO;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiModelInfo;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.MappingTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.support.ArgumentException;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
        mockOriginalTask(fixture);
        when(fixture.transformTaskRepository.update(any(), any())).thenReturn(true);

        fixture.service.updateById(updateDTO(fieldMappingDTO()));

        assertSavedFieldMappingConfig(fixture.fieldMappingRepository);
    }

    @Test
    void updateRejectsFieldMappingWithoutSourceFieldId() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE");

        assertThatThrownBy(() -> fixture.service.updateById(updateDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("源字段不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void updateRejectsFieldMappingWithoutTargetFieldId() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setMappingMode("SOURCE_VALUE");

        assertThatThrownBy(() -> fixture.service.updateById(updateDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("目标字段不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void updateRejectsFieldMappingWithoutMappingMode() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L);

        assertThatThrownBy(() -> fixture.service.updateById(updateDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("取值模式不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void updateRejectsFieldMappingWithInvalidMappingMode() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("UNKNOWN_MODE");

        assertThatThrownBy(() -> fixture.service.updateById(updateDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("取值模式不合法");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void getByIdReturnsFieldMappingConfigForFrontendEditForm() {
        ServiceFixture fixture = fixture();
        when(fixture.transformTaskRepository.getById(1L)).thenReturn(new TransformTask()
                .setId(1L)
                .setRequestMappingId(10L)
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(false)
                .setStatus(true));
        when(fixture.fieldMappingRepository.listByMappingId(10L)).thenReturn(List.of(new FieldMapping()
                .setMappingMode("ADVANCED")
                .setStaticValue(null)
                .setValueMappingId(null)
                .setTransformExpr("{\"composeRule\":{\"sourceFieldPaths\":[\"/firstName\",\"/lastName\"]}}")
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L)
                .setSourceField(new ApiRequestField()
                        .setId(10L)
                        .setFieldCode("firstName")
                        .setFieldName("名"))
                .setTargetField(new ApiRequestField()
                        .setId(20L)
                        .setFieldCode("fullName")
                        .setFieldName("姓名"))));

        TransformTaskVO transformTaskVO = fixture.service.getById(1L);

        assertThat(transformTaskVO.getRequestFieldMappingList())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getSourceFieldId()).isEqualTo(10L);
                    assertThat(fieldMapping.getSourceFieldCode()).isEqualTo("firstName");
                    assertThat(fieldMapping.getSourceFieldName()).isEqualTo("名");
                    assertThat(fieldMapping.getTargetFieldId()).isEqualTo(20L);
                    assertThat(fieldMapping.getTargetFieldCode()).isEqualTo("fullName");
                    assertThat(fieldMapping.getTargetFieldName()).isEqualTo("姓名");
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("ADVANCED");
                    assertThat(fieldMapping.getStaticValue()).isNull();
                    assertThat(fieldMapping.getValueMappingId()).isNull();
                    assertThat(fieldMapping.getTransformExpr()).isEqualTo("{\"composeRule\":{\"sourceFieldPaths\":[\"/firstName\",\"/lastName\"]}}");
                    assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(101L);
                    assertThat(fieldMapping.getConditionRuleId()).isEqualTo(102L);
                    assertThat(fieldMapping.getComposeRuleId()).isEqualTo(103L);
                    assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                });
    }

    @Test
    void importExcelRebuildsResponseFieldIdsAndKeepsGlobalRuleIds() throws Exception {
        ServiceFixture fixture = fixture();
        RequestLocalContextHolder.setTenantId("tenant-import");
        try {
            when(fixture.applicationRepository.listByAppTypeList(List.of("source-type", "target-type")))
                    .thenReturn(List.of(
                            new Application()
                                    .setAppId("source-app")
                                    .setAppType("source-type")
                                    .setAppName("Source"),
                            new Application()
                                    .setAppId("target-app")
                                    .setAppType("target-type")
                                    .setAppName("Target")
                    ));
            when(fixture.apiRepository.getApiByModelCode("source-app", "USER"))
                    .thenReturn(new Api().setId(100L).setAppId("source-app").setModelCode("USER"));
            when(fixture.apiRepository.getApiByModelCode("target-app", "USER"))
                    .thenReturn(new Api().setId(200L).setAppId("target-app").setModelCode("USER"));
            when(fixture.apiResponseFieldRepository.getOne(any()))
                    .thenReturn(new ApiResponseField().setId(1001L).setApiId(100L).setFieldPath("/result/code"))
                    .thenReturn(new ApiResponseField().setId(2001L).setApiId(200L).setFieldPath("/data/status"));

            MockMultipartFile multipartFile = new MockMultipartFile(
                    "file",
                    "transform-task.json",
                    "application/json",
                    JSON.toJSONString(List.of(importResponseMappingExportVO())).getBytes(StandardCharsets.UTF_8)
            );

            fixture.service.importExcel(multipartFile);

            ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
            verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
            assertThat(captor.getValue())
                    .singleElement()
                    .satisfies(fieldMapping -> {
                        assertThat(fieldMapping.getId()).isNull();
                        assertThat(fieldMapping.getMappingId()).isNotNull();
                        assertThat(fieldMapping.getTenantId()).isEqualTo("tenant-import");
                        assertThat(fieldMapping.getSourceFieldId()).isEqualTo(1001L);
                        assertThat(fieldMapping.getTargetFieldId()).isEqualTo(2001L);
                        assertThat(fieldMapping.getValueMappingId()).isEqualTo(99L);
                        assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(101L);
                        assertThat(fieldMapping.getConditionRuleId()).isEqualTo(102L);
                        assertThat(fieldMapping.getComposeRuleId()).isEqualTo(103L);
                        assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                        assertThat(fieldMapping.getTransformExpr()).isEqualTo("{\"typeConversionRule\":{\"type\":\"STRING\"}}");
                    });
            verify(fixture.apiResponseFieldRepository, times(2)).getOne(any());
            verify(fixture.apiRequestFieldRepository, never()).getOne(any());
        } finally {
            RequestLocalContextHolder.remove();
        }
    }

    @Test
    void importExcelCoverTaskOnlyDeletesMatchedTasksBeforeSavingImportedTasks() throws Exception {
        ServiceFixture fixture = fixture();
        RequestLocalContextHolder.setTenantId("tenant-import");
        try {
            when(fixture.applicationRepository.listByAppTypeList(List.of("source-type", "target-type")))
                    .thenReturn(List.of(
                            new Application()
                                    .setAppId("source-app")
                                    .setAppType("source-type")
                                    .setAppName("Source"),
                            new Application()
                                    .setAppId("target-app")
                                    .setAppType("target-type")
                                    .setAppName("Target")
                    ));
            when(fixture.apiRepository.getApiByModelCode("source-app", "USER"))
                    .thenReturn(new Api().setId(100L).setAppId("source-app").setModelCode("USER"));
            when(fixture.apiRepository.getApiByModelCode("target-app", "USER"))
                    .thenReturn(new Api().setId(200L).setAppId("target-app").setModelCode("USER"));
            when(fixture.apiResponseFieldRepository.getOne(any()))
                    .thenReturn(new ApiResponseField().setId(1001L).setApiId(100L).setFieldPath("/result/code"))
                    .thenReturn(new ApiResponseField().setId(2001L).setApiId(200L).setFieldPath("/data/status"));
            when(fixture.transformTaskRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(new TransformTask()
                    .setId(1L)
                    .setSourceAppId("source-app")
                    .setTargetAppId("target-app")
                    .setSourceModelCode("USER")
                    .setTargetModelCode("USER")
                    .setRequestMappingId(10L)
                    .setResponseMappingId(20L)));

            MockMultipartFile multipartFile = new MockMultipartFile(
                    "file",
                    "transform-task.json",
                    "application/json",
                    JSON.toJSONString(List.of(importResponseMappingExportVO())).getBytes(StandardCharsets.UTF_8)
            );

            fixture.service.importExcelCoverTask(multipartFile);

            verify(fixture.transformTaskRepository, never()).deleteByTenantId(any());
            verify(fixture.dataMappingRepository, never()).deleteByTenantId(any());
            verify(fixture.fieldMappingRepository, never()).deleteByTenantId(any());
            verify(fixture.dataMappingRepository).removeById(10L);
            verify(fixture.dataMappingRepository).removeById(20L);
            verify(fixture.fieldMappingRepository).clearFieldMappingCache(10L);
            verify(fixture.fieldMappingRepository).clearFieldMappingCache(20L);
            verify(fixture.transformTaskRepository).removeById(1L);
            verify(fixture.transformTaskRepository).saveBatch(any(Collection.class));
            verify(fixture.dataMappingRepository).saveBatch(any(Collection.class));
            verify(fixture.fieldMappingRepository).saveBatch(any(Collection.class));
        } finally {
            RequestLocalContextHolder.remove();
        }
    }

    @Test
    void saveClearsValueMappingIdWhenMappingModeIsNotValueMapping() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE")
                .setValueMappingId(99L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("SOURCE_VALUE");
                    assertThat(fieldMapping.getValueMappingId()).isNull();
                });
    }

    @Test
    void saveRetainsValueMappingIdWhenMappingModeIsValueMapping() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L)
                .setTypeConversionRuleId(104L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("VALUE_MAPPING");
                    assertThat(fieldMapping.getValueMappingId()).isEqualTo(99L);
                    assertThat(fieldMapping.getTypeConversionRuleId()).isNull();
                });
    }

    @Test
    void saveResponseMappingRetainsValueMappingIdWhenMappingModeIsValueMapping() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L)
                .setTypeConversionRuleId(104L);
        TransformTaskSaveDTO saveDTO = new TransformTaskSaveDTO()
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(false)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(true)
                .setResponseFieldMappingList(List.of(fieldMappingDTO))
                .setStatus(true)
                .setMaxRetries(3);

        fixture.service.save(saveDTO);

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("VALUE_MAPPING");
                    assertThat(fieldMapping.getValueMappingId()).isEqualTo(99L);
                    assertThat(fieldMapping.getTypeConversionRuleId()).isNull();
                    assertThat(fieldMapping.getTransformExpr()).isNull();
                });
    }

    @Test
    void saveAttachesRequestAndResponseFieldMappingsToSeparateDataMappings() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO requestMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE");
        TaskFieldMappingDTO responseMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(30L)
                .setTargetFieldId(40L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L);
        TransformTaskSaveDTO saveDTO = new TransformTaskSaveDTO()
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(true)
                .setRequestFieldMappingList(List.of(requestMapping))
                .setResponseFieldMappingList(List.of(responseMapping))
                .setStatus(true)
                .setMaxRetries(3);

        fixture.service.save(saveDTO);

        ArgumentCaptor<Collection<DataMapping>> dataMappingCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.dataMappingRepository).saveBatch(dataMappingCaptor.capture());
        DataMapping requestDataMapping = dataMappingCaptor.getValue().stream()
                .filter(dataMapping -> MappingTypeEnum.REQUEST.getCode().equals(dataMapping.getMappingType()))
                .findFirst()
                .orElseThrow();
        DataMapping responseDataMapping = dataMappingCaptor.getValue().stream()
                .filter(dataMapping -> MappingTypeEnum.RESPONSE.getCode().equals(dataMapping.getMappingType()))
                .findFirst()
                .orElseThrow();
        assertThat(requestDataMapping.getId()).isNotEqualTo(responseDataMapping.getId());

        ArgumentCaptor<Collection<FieldMapping>> fieldMappingCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(fieldMappingCaptor.capture());
        assertThat(fieldMappingCaptor.getValue())
                .filteredOn(fieldMapping -> fieldMapping.getSourceFieldId().equals(10L))
                .singleElement()
                .satisfies(fieldMapping -> assertThat(fieldMapping.getMappingId()).isEqualTo(requestDataMapping.getId()));
        assertThat(fieldMappingCaptor.getValue())
                .filteredOn(fieldMapping -> fieldMapping.getSourceFieldId().equals(30L))
                .singleElement()
                .satisfies(fieldMapping -> assertThat(fieldMapping.getMappingId()).isEqualTo(responseDataMapping.getId()));
    }

    @Test
    void saveKeepsOnlySourceValueSupportedRules() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE")
                .setStaticValue("ERP")
                .setValueMappingId(99L)
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);

        fixture.service.save(saveDTO(fieldMappingDTO));

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("SOURCE_VALUE");
                    assertThat(fieldMapping.getStaticValue()).isNull();
                    assertThat(fieldMapping.getValueMappingId()).isNull();
                    assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(101L);
                    assertThat(fieldMapping.getConditionRuleId()).isNull();
                    assertThat(fieldMapping.getComposeRuleId()).isNull();
                    assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                    JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
                    assertThat(jsonNode.has("defaultValueRule")).isTrue();
                    assertThat(jsonNode.has("conditionRule")).isFalse();
                    assertThat(jsonNode.has("composeRule")).isFalse();
                    assertThat(jsonNode.has("typeConversionRule")).isTrue();
                });
    }

    @Test
    void saveKeepsOnlyStaticValueSupportedRules() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("STATIC_VALUE")
                .setStaticValue("ERP")
                .setValueMappingId(99L)
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);

        fixture.service.save(saveDTO(fieldMappingDTO));

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("STATIC_VALUE");
                    assertThat(fieldMapping.getStaticValue()).isEqualTo("ERP");
                    assertThat(fieldMapping.getValueMappingId()).isNull();
                    assertThat(fieldMapping.getDefaultRuleId()).isNull();
                    assertThat(fieldMapping.getConditionRuleId()).isNull();
                    assertThat(fieldMapping.getComposeRuleId()).isNull();
                    assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                    JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
                    assertThat(jsonNode.has("defaultValueRule")).isFalse();
                    assertThat(jsonNode.has("conditionRule")).isFalse();
                    assertThat(jsonNode.has("composeRule")).isFalse();
                    assertThat(jsonNode.has("typeConversionRule")).isTrue();
                });
    }

    @Test
    void saveMatchesFrontendCleanedPayloadForAllMappingModes() {
        ServiceFixture fixture = fixture();

        fixture.service.save(saveDTO(frontendCleanedPayloadForAllMappingModes()));

        assertFrontendCleanedPayloadSaved(fixture.fieldMappingRepository);
    }

    @Test
    void updateMatchesFrontendCleanedPayloadForAllMappingModes() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        when(fixture.transformTaskRepository.update(any(), any())).thenReturn(true);

        fixture.service.updateById(updateDTO(frontendCleanedPayloadForAllMappingModes()));

        assertFrontendCleanedPayloadSaved(fixture.fieldMappingRepository);
    }

    private static void assertFrontendCleanedPayloadSaved(FieldMappingRepository fieldMappingRepository) {
        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .extracting(FieldMapping::getMappingMode)
                .containsExactly("SOURCE_VALUE", "STATIC_VALUE", "VALUE_MAPPING", "ADVANCED");
        FieldMapping sourceValueSaved = captor.getValue().stream()
                .filter(fieldMapping -> "SOURCE_VALUE".equals(fieldMapping.getMappingMode()))
                .findFirst()
                .orElseThrow();
        assertThat(sourceValueSaved.getStaticValue()).isNull();
        assertThat(sourceValueSaved.getValueMappingId()).isNull();
        assertThat(sourceValueSaved.getDefaultRuleId()).isEqualTo(101L);
        assertThat(sourceValueSaved.getConditionRuleId()).isNull();
        assertThat(sourceValueSaved.getComposeRuleId()).isNull();
        assertThat(sourceValueSaved.getTypeConversionRuleId()).isEqualTo(106L);
        JsonNode sourceValueJson = readJson(sourceValueSaved.getTransformExpr());
        assertThat(sourceValueJson.has("defaultValueRule")).isTrue();
        assertThat(sourceValueJson.has("conditionRule")).isFalse();
        assertThat(sourceValueJson.has("composeRule")).isFalse();
        assertThat(sourceValueJson.at("/typeConversionRule/sourcePattern").asText()).isEqualTo("yyyyMMdd");
        assertThat(sourceValueJson.at("/typeConversionRule/targetPattern").asText()).isEqualTo("yyyy-MM-dd");

        FieldMapping staticValueSaved = captor.getValue().stream()
                .filter(fieldMapping -> "STATIC_VALUE".equals(fieldMapping.getMappingMode()))
                .findFirst()
                .orElseThrow();
        assertThat(staticValueSaved.getStaticValue()).isEqualTo("ERP");
        assertThat(staticValueSaved.getValueMappingId()).isNull();
        assertThat(staticValueSaved.getDefaultRuleId()).isNull();
        assertThat(staticValueSaved.getConditionRuleId()).isNull();
        assertThat(staticValueSaved.getComposeRuleId()).isNull();
        assertThat(staticValueSaved.getTypeConversionRuleId()).isEqualTo(107L);
        JsonNode staticValueJson = readJson(staticValueSaved.getTransformExpr());
        assertThat(staticValueJson.has("defaultValueRule")).isFalse();
        assertThat(staticValueJson.has("conditionRule")).isFalse();
        assertThat(staticValueJson.has("composeRule")).isFalse();
        assertThat(staticValueJson.at("/typeConversionRule/type").asText()).isEqualTo("DECIMAL_SCALE");

        FieldMapping valueMappingSaved = captor.getValue().stream()
                .filter(fieldMapping -> "VALUE_MAPPING".equals(fieldMapping.getMappingMode()))
                .findFirst()
                .orElseThrow();
        assertThat(valueMappingSaved.getStaticValue()).isNull();
        assertThat(valueMappingSaved.getValueMappingId()).isEqualTo(99L);
        assertThat(valueMappingSaved.getDefaultRuleId()).isNull();
        assertThat(valueMappingSaved.getConditionRuleId()).isNull();
        assertThat(valueMappingSaved.getComposeRuleId()).isNull();
        assertThat(valueMappingSaved.getTypeConversionRuleId()).isNull();
        assertThat(valueMappingSaved.getTransformExpr()).isNull();

        FieldMapping advancedSaved = captor.getValue().stream()
                .filter(fieldMapping -> "ADVANCED".equals(fieldMapping.getMappingMode()))
                .findFirst()
                .orElseThrow();
        assertThat(advancedSaved.getStaticValue()).isNull();
        assertThat(advancedSaved.getValueMappingId()).isNull();
        assertThat(advancedSaved.getDefaultRuleId()).isEqualTo(101L);
        assertThat(advancedSaved.getConditionRuleId()).isEqualTo(105L);
        assertThat(advancedSaved.getComposeRuleId()).isEqualTo(109L);
        assertThat(advancedSaved.getTypeConversionRuleId()).isEqualTo(108L);
        JsonNode advancedJson = readJson(advancedSaved.getTransformExpr());
        assertThat(advancedJson.at("/conditionRule/leftPath").asText()).isEqualTo("/payStatus");
        assertThat(advancedJson.at("/conditionRule/rightValue").asText()).isEqualTo("PAID");
        assertThat(advancedJson.at("/composeRule/sourceFieldPaths/0").asText()).isEqualTo("/files/fileName");
        assertThat(advancedJson.at("/composeRule/separator").asText()).isEqualTo(":");
        assertThat(advancedJson.at("/defaultValueRule/value").asText()).isEqualTo("UNKNOWN");
        assertThat(advancedJson.at("/typeConversionRule/trueValues/0").asText()).isEqualTo("Y");
    }

    @Test
    void saveRejectsFieldMappingWithoutSourceFieldId() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE");

        assertThatThrownBy(() -> fixture.service.save(saveDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("源字段不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsFieldMappingWithoutTargetFieldId() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setMappingMode("SOURCE_VALUE");

        assertThatThrownBy(() -> fixture.service.save(saveDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("目标字段不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsFieldMappingWithoutMappingMode() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L);

        assertThatThrownBy(() -> fixture.service.save(saveDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("取值模式不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsFieldMappingWithInvalidMappingMode() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("UNKNOWN_MODE");

        assertThatThrownBy(() -> fixture.service.save(saveDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("取值模式不合法");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsDuplicateFieldMappingWithSameTargetModeAndEffectiveConfig() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO first = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE")
                .setTypeConversionRuleId(106L)
                .setTransformExpr("""
                        {"typeConversionRule":{"sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}}
                        """);
        TaskFieldMappingDTO second = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE")
                .setTypeConversionRuleId(106L)
                .setTransformExpr("""
                        {"typeConversionRule":{"sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}}
                        """);

        assertThatThrownBy(() -> fixture.service.save(saveDTO(List.of(first, second))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("第2条请求字段映射重复");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsDuplicateStaticValueMappingIgnoringSourceField() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO first = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("STATIC_VALUE")
                .setStaticValue("ERP");
        TaskFieldMappingDTO second = new TaskFieldMappingDTO()
                .setSourceFieldId(11L)
                .setTargetFieldId(20L)
                .setMappingMode("STATIC_VALUE")
                .setStaticValue("ERP");

        assertThatThrownBy(() -> fixture.service.save(saveDTO(List.of(first, second))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("第2条请求字段映射重复");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveAllowsSameTargetFieldWithDifferentMappingModes() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO sourceValueMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE");
        TaskFieldMappingDTO staticValueMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(11L)
                .setTargetFieldId(20L)
                .setMappingMode("STATIC_VALUE")
                .setStaticValue("ERP");

        fixture.service.save(saveDTO(List.of(sourceValueMapping, staticValueMapping)));

        verify(fixture.fieldMappingRepository).saveBatch(any(Collection.class));
    }

    @Test
    void updateRejectsDuplicateFieldMappingWithSameTargetModeAndEffectiveConfig() {
        ServiceFixture fixture = fixture();
        mockOriginalTask(fixture);
        TaskFieldMappingDTO first = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L);
        TaskFieldMappingDTO second = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L);

        assertThatThrownBy(() -> fixture.service.updateById(updateDTO(List.of(first, second))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("第2条请求字段映射重复");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsEmptyResponseFieldMappingListWhenResponseTransformEnabled() {
        ServiceFixture fixture = fixture();
        TransformTaskSaveDTO saveDTO = new TransformTaskSaveDTO()
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(false)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(true)
                .setResponseFieldMappingList(List.of())
                .setStatus(true)
                .setMaxRetries(3);

        assertThatThrownBy(() -> fixture.service.save(saveDTO))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("响应字段映射列表不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsStaticValueMappingWithoutStaticValue() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("STATIC_VALUE");

        assertThatThrownBy(() -> fixture.service.save(saveDTO(fieldMappingDTO)))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("固定值不能为空");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveRejectsRequiredRuleTemplateParamWhenUnresolved() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("{}")
                .setConditionRuleId(105L);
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

        assertThatThrownBy(() -> fixture.service.save(saveDTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则模板参数未配置");

        verify(fixture.fieldMappingRepository, never()).saveBatch(any(Collection.class));
    }

    @Test
    void saveAppliesTemplateParamBindingsToRuleSnapshot() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("""
                        {
                          "conditionRule": {
                            "rightValue": "SUCCESS"
                          },
                          "typeConversionRule": {
                            "sourcePattern": "yyyy/MM/dd",
                            "targetPattern": "yyyy-MM-dd"
                          }
                        }
                        """)
                .setConditionRuleId(105L)
                .setTypeConversionRuleId(106L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        FieldMapping fieldMapping = captor.getValue().iterator().next();
        JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
        assertThat(jsonNode.at("/conditionRule/leftPath").asText()).isEqualTo("/payStatus");
        assertThat(jsonNode.at("/conditionRule/rightValue").asText()).isEqualTo("SUCCESS");
        assertThat(jsonNode.at("/typeConversionRule/sourcePattern").asText()).isEqualTo("yyyy/MM/dd");
        assertThat(jsonNode.at("/typeConversionRule/targetPattern").asText()).isEqualTo("yyyy-MM-dd");
    }

    @Test
    void saveAppliesTemplateParamBindingsToDecimalTypeConversionRuleSnapshot() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("""
                        {
                          "typeConversionRule": {
                            "scale": 4,
                            "roundingMode": "HALF_UP"
                          }
                        }
                        """)
                .setTypeConversionRuleId(107L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        FieldMapping fieldMapping = captor.getValue().iterator().next();
        JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
        assertThat(jsonNode.at("/typeConversionRule/type").asText()).isEqualTo("DECIMAL_SCALE");
        assertThat(jsonNode.at("/typeConversionRule/scale").asInt()).isEqualTo(4);
        assertThat(jsonNode.at("/typeConversionRule/roundingMode").asText()).isEqualTo("HALF_UP");
    }

    @Test
    void saveAppliesTemplateParamBindingsToBooleanTypeConversionRuleSnapshot() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("""
                        {
                          "typeConversionRule": {
                            "trueValues": ["Y", "YES"],
                            "falseValues": ["N", "NO"]
                          }
                        }
                        """)
                .setTypeConversionRuleId(108L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        FieldMapping fieldMapping = captor.getValue().iterator().next();
        JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
        assertThat(jsonNode.at("/typeConversionRule/type").asText()).isEqualTo("BOOLEAN_NORMALIZE");
        assertThat(jsonNode.at("/typeConversionRule/trueValues/0").asText()).isEqualTo("Y");
        assertThat(jsonNode.at("/typeConversionRule/trueValues/1").asText()).isEqualTo("YES");
        assertThat(jsonNode.at("/typeConversionRule/falseValues/0").asText()).isEqualTo("N");
        assertThat(jsonNode.at("/typeConversionRule/falseValues/1").asText()).isEqualTo("NO");
    }

    @Test
    void saveGeneratesComposeTemplateFromSourceFieldPathsAndSeparator() {
        ServiceFixture fixture = fixture();
        TaskFieldMappingDTO fieldMappingDTO = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("""
                        {
                          "composeRule": {
                            "sourceFieldPaths": ["/files/fileName", "/files/fileUrl"],
                            "separator": ":"
                          }
                        }
                        """)
                .setComposeRuleId(109L);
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

        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fixture.fieldMappingRepository).saveBatch(captor.capture());
        FieldMapping fieldMapping = captor.getValue().iterator().next();
        JsonNode jsonNode = readJson(fieldMapping.getTransformExpr());
        assertThat(jsonNode.at("/composeRule/type").asText()).isEqualTo("TEMPLATE");
        assertThat(jsonNode.at("/composeRule/sourceFieldPaths/0").asText()).isEqualTo("/files/fileName");
        assertThat(jsonNode.at("/composeRule/sourceFieldPaths/1").asText()).isEqualTo("/files/fileUrl");
        assertThat(jsonNode.at("/composeRule/separator").asText()).isEqualTo(":");
        assertThat(jsonNode.at("/composeRule/template").asText()).isEqualTo("${fileName}:${fileUrl}");
    }

    private static ServiceFixture fixture() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApiModelRepository apiModelRepository = mock(ApiModelRepository.class);
        MappingRuleRepository mappingRuleRepository = mock(MappingRuleRepository.class);
        TransformTaskServiceImpl service = new TransformTaskServiceImpl(
                transformTaskRepository,
                dataMappingRepository,
                fieldMappingRepository,
                apiRequestFieldRepository,
                apiResponseFieldRepository,
                apiRepository,
                applicationRepository,
                apiModelRepository,
                mappingRuleRepository,
                new MappingRuleConfigParser(),
                new MappingRuleSkeletonProvider(),
                new MappingModePluginRegistry()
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
        when(apiRequestFieldRepository.getById(10L)).thenReturn(new ApiRequestField()
                .setId(10L)
                .setFieldPath("/payStatus"));
        when(mappingRuleRepository.getById(101L)).thenReturn(mappingRule(101L, "DEFAULT", """
                {"type":"STATIC","value":"UNKNOWN"}
                """));
        when(mappingRuleRepository.getById(102L)).thenReturn(mappingRule(102L, "CONDITION", """
                {"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"PAID"}
                """, """
                [{"name":"sourceFieldPath","type":"SOURCE_FIELD_PATH","required":true}]
                """));
        when(mappingRuleRepository.getById(103L)).thenReturn(mappingRule(103L, "COMPOSE", """
                {"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"template":"${firstName} ${lastName}"}
                """, """
                [{"name":"sourceFieldPaths","type":"SOURCE_FIELD_PATHS","required":true}]
                """));
        when(mappingRuleRepository.getById(104L)).thenReturn(mappingRule(104L, "TYPE_CONVERSION", """
                {"type":"DATE_FORMAT","sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}
                """, """
                [{"name":"sourcePattern","type":"TEXT","required":true},{"name":"targetPattern","type":"TEXT","required":true}]
                """));
        when(mappingRuleRepository.getById(105L)).thenReturn(mappingRule(105L, "CONDITION", """
                {"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"${rightValue}"}
                """, """
                [{"name":"sourceFieldPath","type":"SOURCE_FIELD_PATH","required":true},{"name":"rightValue","type":"TEXT","required":true}]
                """));
        when(mappingRuleRepository.getById(106L)).thenReturn(mappingRule(106L, "TYPE_CONVERSION", """
                {"type":"DATE_FORMAT","sourcePattern":"${sourcePattern}","targetPattern":"${targetPattern}"}
                """, """
                [{"name":"sourcePattern","type":"TEXT","required":true},{"name":"targetPattern","type":"TEXT","required":true}]
                """));
        when(mappingRuleRepository.getById(107L)).thenReturn(mappingRule(107L, "TYPE_CONVERSION", """
                {"type":"DECIMAL_SCALE","scale":"${scale}","roundingMode":"${roundingMode}"}
                """, """
                [{"name":"scale","type":"NUMBER","required":true},{"name":"roundingMode","type":"SELECT","required":true}]
                """));
        when(mappingRuleRepository.getById(108L)).thenReturn(mappingRule(108L, "TYPE_CONVERSION", """
                {"type":"BOOLEAN_NORMALIZE","trueValues":["${trueValues}"],"falseValues":["${falseValues}"]}
                """, """
                [{"name":"trueValues","type":"TEXT_ARRAY","required":true},{"name":"falseValues","type":"TEXT_ARRAY","required":true}]
                """));
        when(mappingRuleRepository.getById(109L)).thenReturn(mappingRule(109L, "COMPOSE", """
                {"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"separator":"${separator}"}
                """, """
                [{"name":"sourceFieldPaths","type":"SOURCE_FIELD_PATHS","required":true},{"name":"separator","type":"TEXT","required":true}]
                """));
        when(dataMappingRepository.saveBatch(any(Collection.class))).thenReturn(true);
        when(fieldMappingRepository.saveBatch(any(Collection.class))).thenReturn(true);
        when(transformTaskRepository.save(any())).thenReturn(true);
        return new ServiceFixture(
                service,
                transformTaskRepository,
                dataMappingRepository,
                fieldMappingRepository,
                apiRequestFieldRepository,
                apiResponseFieldRepository,
                apiRepository,
                applicationRepository
        );
    }

    private static TaskFieldMappingDTO fieldMappingDTO() {
        return new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("ADVANCED")
                .setStaticValue("ERP")
                .setTransformExpr("{\"composeRule\":{\"sourceFieldPaths\":[\"/firstName\",\"/lastName\"]}}")
                .setValueMappingId(99L)
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L);
    }

    private static TransformTaskExportVO importResponseMappingExportVO() {
        FieldMapping exportedResponseFieldMapping = new FieldMapping()
                .setId(9001L)
                .setMappingId(900L)
                .setSourceFieldId(901L)
                .setTargetFieldId(902L)
                .setSourceField(new ApiRequestField().setFieldPath("/result/code"))
                .setTargetField(new ApiRequestField().setFieldPath("/data/status"))
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L)
                .setDefaultRuleId(101L)
                .setConditionRuleId(102L)
                .setComposeRuleId(103L)
                .setTypeConversionRuleId(104L)
                .setTransformExpr("{\"typeConversionRule\":{\"type\":\"STRING\"}}");
        return new TransformTaskExportVO()
                .setTaskName("用户同步")
                .setSourceAppType("source-type")
                .setSourceModelCode("USER")
                .setSourceModelName("用户")
                .setTargetAppType("target-type")
                .setTargetModelCode("USER")
                .setTargetModelName("用户")
                .setRequestTransform(false)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(true)
                .setResponseDataMapping(new DataMapping()
                        .setId(900L)
                        .setMappingType(MappingTypeEnum.RESPONSE.getCode())
                        .setMappingName("响应映射")
                        .setModelCode("USER")
                        .setStatus(true))
                .setResponseFieldMappingList(List.of(exportedResponseFieldMapping))
                .setStatus(true)
                .setMaxRetries(3);
    }

    private static List<TaskFieldMappingDTO> frontendCleanedPayloadForAllMappingModes() {
        TaskFieldMappingDTO sourceValueMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(20L)
                .setMappingMode("SOURCE_VALUE")
                .setTransformExpr("""
                        {
                          "defaultValueRule": {
                            "value": "UNKNOWN"
                          },
                          "typeConversionRule": {
                            "sourcePattern": "yyyyMMdd",
                            "targetPattern": "yyyy-MM-dd"
                          }
                        }
                        """)
                .setDefaultRuleId(101L)
                .setTypeConversionRuleId(106L);
        TaskFieldMappingDTO staticValueMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(11L)
                .setTargetFieldId(21L)
                .setMappingMode("STATIC_VALUE")
                .setStaticValue("ERP")
                .setTransformExpr("""
                        {
                          "typeConversionRule": {
                            "scale": 2,
                            "roundingMode": "HALF_UP"
                          }
                        }
                        """)
                .setTypeConversionRuleId(107L);
        TaskFieldMappingDTO valueMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(12L)
                .setTargetFieldId(22L)
                .setMappingMode("VALUE_MAPPING")
                .setValueMappingId(99L);
        TaskFieldMappingDTO advancedMapping = new TaskFieldMappingDTO()
                .setSourceFieldId(10L)
                .setTargetFieldId(23L)
                .setMappingMode("ADVANCED")
                .setTransformExpr("""
                        {
                          "conditionRule": {
                            "rightValue": "PAID"
                          },
                          "composeRule": {
                            "sourceFieldPaths": ["/files/fileName", "/files/fileUrl"],
                            "separator": ":"
                          },
                          "defaultValueRule": {
                            "value": "UNKNOWN"
                          },
                          "typeConversionRule": {
                            "trueValues": ["Y", "YES"],
                            "falseValues": ["N", "NO"]
                          }
                        }
                        """)
                .setConditionRuleId(105L)
                .setComposeRuleId(109L)
                .setDefaultRuleId(101L)
                .setTypeConversionRuleId(108L);
        return List.of(sourceValueMapping, staticValueMapping, valueMapping, advancedMapping);
    }

    private static TransformTaskSaveDTO saveDTO(TaskFieldMappingDTO fieldMappingDTO) {
        return saveDTO(List.of(fieldMappingDTO));
    }

    private static TransformTaskSaveDTO saveDTO(List<TaskFieldMappingDTO> fieldMappingDTOList) {
        return new TransformTaskSaveDTO()
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(false)
                .setRequestFieldMappingList(fieldMappingDTOList)
                .setStatus(true)
                .setMaxRetries(3);
    }

    private static TransformTaskUpdateDTO updateDTO(TaskFieldMappingDTO fieldMappingDTO) {
        return updateDTO(List.of(fieldMappingDTO));
    }

    private static TransformTaskUpdateDTO updateDTO(List<TaskFieldMappingDTO> fieldMappingDTOList) {
        return new TransformTaskUpdateDTO()
                .setId(1L)
                .setTaskName("用户同步")
                .setSourceAppId("source-app")
                .setTargetAppId("target-app")
                .setModelCode("USER")
                .setRequestTransform(true)
                .setRequestShouldReEncrypt(false)
                .setResponseShouldReEncrypt(false)
                .setResponseTransform(false)
                .setRequestFieldMappingList(fieldMappingDTOList)
                .setStatus(true)
                .setMaxRetries(3);
    }

    private static void mockOriginalTask(ServiceFixture fixture) {
        when(fixture.transformTaskRepository.getById(1L)).thenReturn(new TransformTask()
                .setId(1L)
                .setSourceAppId("source-app")
                .setSourceModelCode("USER"));
    }

    private static void assertSavedFieldMappingConfig(FieldMappingRepository fieldMappingRepository) {
        ArgumentCaptor<Collection<FieldMapping>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(fieldMappingRepository).saveBatch(captor.capture());
        assertThat(captor.getValue())
                .singleElement()
                .satisfies(fieldMapping -> {
                    assertThat(fieldMapping.getMappingMode()).isEqualTo("ADVANCED");
                    assertThat(fieldMapping.getStaticValue()).isNull();
                    assertMappingRuleSnapshot(fieldMapping.getTransformExpr());
                    assertThat(fieldMapping.getValueMappingId()).isNull();
                    assertThat(fieldMapping.getDefaultRuleId()).isEqualTo(101L);
                    assertThat(fieldMapping.getConditionRuleId()).isEqualTo(102L);
                    assertThat(fieldMapping.getComposeRuleId()).isEqualTo(103L);
                    assertThat(fieldMapping.getTypeConversionRuleId()).isEqualTo(104L);
                });
    }

    private static void assertMappingRuleSnapshot(String transformExpr) {
        JsonNode jsonNode = readJson(transformExpr);
        assertThat(jsonNode.at("/defaultValueRule/type").asText()).isEqualTo("STATIC");
        assertThat(jsonNode.at("/defaultValueRule/value").asText()).isEqualTo("UNKNOWN");
        assertThat(jsonNode.at("/conditionRule/leftPath").asText()).isEqualTo("/payStatus");
        assertThat(jsonNode.at("/conditionRule/operator").asText()).isEqualTo("EQ");
        assertThat(jsonNode.at("/conditionRule/rightValue").asText()).isEqualTo("PAID");
        assertThat(jsonNode.at("/composeRule/type").asText()).isEqualTo("TEMPLATE");
        assertThat(jsonNode.at("/composeRule/sourceFieldPaths/0").asText()).isEqualTo("/firstName");
        assertThat(jsonNode.at("/composeRule/sourceFieldPaths/1").asText()).isEqualTo("/lastName");
        assertThat(jsonNode.at("/composeRule/template").asText()).isEqualTo("${firstName} ${lastName}");
        assertThat(jsonNode.at("/typeConversionRule/type").asText()).isEqualTo("DATE_FORMAT");
        assertThat(jsonNode.at("/typeConversionRule/sourcePattern").asText()).isEqualTo("yyyyMMdd");
        assertThat(jsonNode.at("/typeConversionRule/targetPattern").asText()).isEqualTo("yyyy-MM-dd");
    }

    private static JsonNode readJson(String transformExpr) {
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.readTree(transformExpr);
        } catch (Exception ex) {
            throw new AssertionError("transformExpr不是合法JSON: " + transformExpr, ex);
        }
    }

    private static MappingRule mappingRule(Long id, String ruleType, String ruleConfig) {
        return mappingRule(id, ruleType, ruleConfig, null);
    }

    private static MappingRule mappingRule(Long id, String ruleType, String ruleConfig, String templateParams) {
        return new MappingRule()
                .setId(id)
                .setRuleType(ruleType)
                .setRuleConfig(ruleConfig)
                .setTemplateParams(templateParams);
    }

    private record ServiceFixture(TransformTaskServiceImpl service,
                                  TransformTaskRepository transformTaskRepository,
                                  DataMappingRepository dataMappingRepository,
                                  FieldMappingRepository fieldMappingRepository,
                                  ApiRequestFieldRepository apiRequestFieldRepository,
                                  ApiResponseFieldRepository apiResponseFieldRepository,
                                  ApiRepository apiRepository,
                                  ApplicationRepository applicationRepository) {
    }
}
