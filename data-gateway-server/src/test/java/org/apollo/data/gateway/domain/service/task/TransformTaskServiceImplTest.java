package org.apollo.data.gateway.domain.service.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.apollo.data.gateway.domain.model.dto.task.TaskFieldMappingDTO;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.MappingRuleRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.DataMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleConfigParser;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleSkeletonProvider;
import org.apollo.data.gateway.infrastructure.framework.mapping.mode.MappingModePluginRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronization;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class TransformTaskServiceImplTest {

    @BeforeEach
    void setUpTenantContext() {
        RequestLocalContextHolder.setTenantId("tenant-1");
    }

    @AfterEach
    void clearTenantContext() {
        RequestLocalContextHolder.remove();
    }

    private StringRedisTemplate redisTemplate() {
        StringRedisTemplate stringRedisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        return stringRedisTemplate;
    }

    @Test
    void refreshCacheClearsReferencedFieldMappingCachesBeforeRebuildingTaskCaches() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        TransformTaskServiceImpl service = service(transformTaskRepository, fieldMappingRepository);
        when(transformTaskRepository.list()).thenReturn(List.of(
                new TransformTask()
                        .setSourceAppId("source-app")
                        .setSourceModelCode("source-model")
                        .setRequestMappingId(101L)
                        .setResponseMappingId(202L),
                new TransformTask()
                        .setSourceAppId("source-app")
                        .setSourceModelCode("source-model")
                        .setRequestMappingId(101L)));

        boolean refreshed = service.refreshCache(null);

        assertThat(refreshed).isTrue();
        verify(fieldMappingRepository).clearFieldMappingCache(101L);
        verify(fieldMappingRepository).clearFieldMappingCache(202L);
        verify(fieldMappingRepository, times(2)).clearFieldMappingCache(anyLong());
        verify(transformTaskRepository).clearTransformTaskListCache("source-app", "source-model");
        verify(transformTaskRepository).listByAppIdAndModelCode("source-app", "source-model");
    }

    @Test
    void fullCoverImportRejectsEmptyImportFileBeforeDeletingTenantData() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                mock(DataMappingRepository.class), mock(FieldMappingRepository.class));
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", "[]".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.importExcel(file, "FULL_COVER"))
                .hasMessageContaining("导入数据不能为空");

        verify(transformTaskRepository, never()).deleteByTenantId(any());
    }

    @Test
    void fullCoverImportValidatesMappingsAndPreservesRuntimeConfig() throws Exception {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                dataMappingRepository, fieldMappingRepository, apiRequestFieldRepository, apiResponseFieldRepository);
        when(transformTaskRepository.list()).thenReturn(List.of(new TransformTask()
                .setSourceAppId("source-app")
                .setSourceModelCode("source-model")
                .setRequestMappingId(901L)));
        when(apiRequestFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiRequestField().setId(11L).setApiId(101L).setFieldPath("$.source"),
                new ApiRequestField().setId(12L).setApiId(202L).setFieldPath("$.target")));
        when(apiResponseFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiResponseField().setId(21L).setApiId(101L).setFieldPath("$.source"),
                new ApiResponseField().setId(22L).setApiId(202L).setFieldPath("$.target")));
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", importJson().getBytes(StandardCharsets.UTF_8));

        Boolean imported = service.importExcel(file, "FULL_COVER");

        assertThat(imported).isTrue();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TransformTask>> taskCaptor = ArgumentCaptor.forClass(List.class);
        verify(transformTaskRepository).saveOrUpdateBatch(taskCaptor.capture());
        TransformTask task = taskCaptor.getValue().get(0);
        assertThat(task.getStatus()).isTrue();
        assertThat(task.getMaxRetries()).isEqualTo(2);
        assertThat(task.getTaskId()).isNotBlank();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DataMapping>> dataMappingCaptor = ArgumentCaptor.forClass(List.class);
        verify(dataMappingRepository).saveBatch(dataMappingCaptor.capture());
        assertThat(dataMappingCaptor.getValue()).anySatisfy(mapping -> {
            assertThat(mapping.getMappingType()).isEqualTo("request");
            assertThat(mapping.getModelCode()).isEqualTo("source-model");
        }).anySatisfy(mapping -> {
            assertThat(mapping.getMappingType()).isEqualTo("response");
            assertThat(mapping.getModelCode()).isEqualTo("target-model");
        });

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<FieldMapping>> fieldMappingCaptor = ArgumentCaptor.forClass(List.class);
        verify(fieldMappingRepository).saveBatch(fieldMappingCaptor.capture());
        assertThat(fieldMappingCaptor.getValue()).hasSize(2)
                .allSatisfy(fieldMapping -> assertThat(fieldMapping.getStaticValue()).isEqualTo("fixed"));
        verify(transformTaskRepository, atLeastOnce()).clearTransformTaskListCache("source-app", "source-model");
        verify(fieldMappingRepository).clearFieldMappingCache(901L);
        verify(fieldMappingRepository, atLeast(3)).clearFieldMappingCache(anyLong());
        verify(apiRequestFieldRepository, times(1)).list(any(LambdaQueryWrapper.class));
        verify(apiResponseFieldRepository, times(1)).list(any(LambdaQueryWrapper.class));
        verify(apiRequestFieldRepository, never()).getOne(any());
        verify(apiResponseFieldRepository, never()).getOne(any());
    }

    @Test
    void missingImportModeDefaultsToUpdateCoverInsteadOfTenantWipe() throws Exception {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                dataMappingRepository, fieldMappingRepository,
                apiRequestFieldRepository, apiResponseFieldRepository);
        when(transformTaskRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", "[]".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.importExcel(file, null)).hasMessageContaining("导入数据不能为空");

        verify(transformTaskRepository, never()).deleteByTenantId(any());
        verify(dataMappingRepository, never()).deleteByTenantId(any());
        verify(fieldMappingRepository, never()).deleteByTenantId(any());
    }

    @Test
    void updateCoverImportPreservesMatchedTaskIdentity() throws Exception {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                dataMappingRepository, fieldMappingRepository,
                apiRequestFieldRepository, apiResponseFieldRepository);
        when(apiRequestFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiRequestField().setId(11L).setApiId(101L).setFieldPath("$.source"),
                new ApiRequestField().setId(12L).setApiId(202L).setFieldPath("$.target")));
        when(apiResponseFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiResponseField().setId(21L).setApiId(101L).setFieldPath("$.source"),
                new ApiResponseField().setId(22L).setApiId(202L).setFieldPath("$.target")));
        TransformTask existingTask = new TransformTask()
                .setId(55L)
                .setTaskId("existing-task-id")
                .setSourceAppId("source-app")
                .setSourceModelCode("source-model")
                .setRequestMappingId(901L);
        when(transformTaskRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(existingTask));
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", importJson().getBytes(StandardCharsets.UTF_8));

        Boolean imported = service.importExcelCoverTask(file);

        assertThat(imported).isTrue();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TransformTask>> taskCaptor = ArgumentCaptor.forClass(List.class);
        verify(transformTaskRepository).saveOrUpdateBatch(taskCaptor.capture());
        assertThat(taskCaptor.getValue().get(0).getId()).isEqualTo(55L);
        assertThat(taskCaptor.getValue().get(0).getTaskId()).isEqualTo("existing-task-id");
        verify(transformTaskRepository, never()).removeById(anyLong());
        verify(transformTaskRepository, atLeastOnce()).clearTransformTaskListCache("source-app", "source-model");
    }

    @Test
    void concurrentImportIsRejectedBeforeChangingTenantData() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        StringRedisTemplate stringRedisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                dataMappingRepository, fieldMappingRepository,
                mock(ApiRequestFieldRepository.class), mock(ApiResponseFieldRepository.class),
                stringRedisTemplate);
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", "[]".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.importExcelCoverTask(file))
                .hasMessageContaining("同一租户的任务配置正在导入");

        verify(transformTaskRepository, never()).deleteByTenantId(any());
        verify(transformTaskRepository, never()).saveOrUpdateBatch(any());
    }

    @Test
    void importLockIsReleasedAfterTransactionCompletion() throws Exception {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        DataMappingRepository dataMappingRepository = mock(DataMappingRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        ApiRequestFieldRepository apiRequestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository apiResponseFieldRepository = mock(ApiResponseFieldRepository.class);
        StringRedisTemplate stringRedisTemplate = redisTemplate();
        TransformTaskServiceImpl service = importService(transformTaskRepository,
                dataMappingRepository, fieldMappingRepository,
                apiRequestFieldRepository, apiResponseFieldRepository, stringRedisTemplate);
        when(transformTaskRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(apiRequestFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiRequestField().setId(11L).setApiId(101L).setFieldPath("$.source"),
                new ApiRequestField().setId(12L).setApiId(202L).setFieldPath("$.target")));
        when(apiResponseFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiResponseField().setId(21L).setApiId(101L).setFieldPath("$.source"),
                new ApiResponseField().setId(22L).setApiId(202L).setFieldPath("$.target")));
        MockMultipartFile file = new MockMultipartFile(
                "file", "tasks.json", "application/json", importJson().getBytes(StandardCharsets.UTF_8));
        TransactionSynchronizationManager.initSynchronization();
        try {
            Boolean imported = service.importExcelCoverTask(file);

            assertThat(imported).isTrue();
            assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(2);
            TransactionSynchronizationManager.getSynchronizations().get(0)
                    .afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
            verify(stringRedisTemplate).execute(any(DefaultRedisScript.class),
                    eq(List.of("data-gateway:transform_task_import_lock:tenant-1")), anyString());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private String importJson() {
        return """
                [{
                  "taskName": "task",
                  "sourceAppType": "source-app-type",
                  "sourceModelCode": "source-model",
                  "targetAppType": "target-app-type",
                  "targetModelCode": "target-model",
                  "targetParamRuleSchema": {},
                  "requestTransform": true,
                  "requestShouldReEncrypt": false,
                  "responseShouldReEncrypt": false,
                  "responseTransform": true,
                  "status": true,
                  "maxRetries": 2,
                  "requestDataMapping": {"modelCode": "bad", "mappingType": "response", "status": true},
                  "requestFieldMappingList": [{
                    "sourceFieldPath": "$.source",
                    "targetFieldPath": "$.target",
                    "mappingMode": "STATIC_VALUE",
                    "staticValue": "fixed"
                  }],
                  "responseDataMapping": {"modelCode": "bad", "mappingType": "request", "status": false},
                  "responseFieldMappingList": [{
                    "sourceFieldPath": "$.source",
                    "targetFieldPath": "$.target",
                    "mappingMode": "STATIC_VALUE",
                    "staticValue": "fixed"
                  }]
                }]
                """;
    }

    private TransformTaskServiceImpl importService(TransformTaskRepository transformTaskRepository,
                                                   DataMappingRepository dataMappingRepository,
                                                   FieldMappingRepository fieldMappingRepository) {
        return importService(transformTaskRepository, dataMappingRepository, fieldMappingRepository,
                mock(ApiRequestFieldRepository.class), mock(ApiResponseFieldRepository.class));
    }

    private TransformTaskServiceImpl importService(TransformTaskRepository transformTaskRepository,
                                                   DataMappingRepository dataMappingRepository,
                                                   FieldMappingRepository fieldMappingRepository,
                                                   ApiRequestFieldRepository apiRequestFieldRepository,
                                                   ApiResponseFieldRepository apiResponseFieldRepository) {
        return importService(transformTaskRepository, dataMappingRepository, fieldMappingRepository,
                apiRequestFieldRepository, apiResponseFieldRepository, redisTemplate());
    }

    private TransformTaskServiceImpl importService(TransformTaskRepository transformTaskRepository,
                                                   DataMappingRepository dataMappingRepository,
                                                   FieldMappingRepository fieldMappingRepository,
                                                   ApiRequestFieldRepository apiRequestFieldRepository,
                                                   ApiResponseFieldRepository apiResponseFieldRepository,
                                                   StringRedisTemplate stringRedisTemplate) {
        Application sourceApplication = new Application()
                .setAppId("source-app").setAppType("source-app-type").setAppName("source");
        Application targetApplication = new Application()
                .setAppId("target-app").setAppType("target-app-type").setAppName("target");
        Model sourceModel = new Model().setCode("source-model").setName("source model");
        Model targetModel = new Model().setCode("target-model").setName("target model");
        Api sourceApi = new Api().setId(101L).setApiRole(ApiRoleEnum.SOURCE.getCode());
        Api targetApi = new Api().setId(202L).setApiRole(ApiRoleEnum.TARGET.getCode());

        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.listByAppTypeList(any()))
                .thenReturn(List.of(sourceApplication, targetApplication));
        ModelRepository modelRepository = mock(ModelRepository.class);
        when(modelRepository.getByCode("source-app-type", "source-model")).thenReturn(sourceModel);
        when(modelRepository.getByCode("target-app-type", "target-model")).thenReturn(targetModel);
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getApiByModelCode("source-app", "source-model")).thenReturn(sourceApi);
        when(apiRepository.getApiByModelCode("target-app", "target-model")).thenReturn(targetApi);
        MappingRuleSkeletonProvider skeletonProvider = new MappingRuleSkeletonProvider();

        return new TransformTaskServiceImpl(
                transformTaskRepository,
                dataMappingRepository,
                fieldMappingRepository,
                apiRequestFieldRepository,
                apiResponseFieldRepository,
                apiRepository,
                applicationRepository,
                modelRepository,
                mock(MappingRuleRepository.class),
                new MappingRuleConfigParser(skeletonProvider),
                skeletonProvider,
                new MappingModePluginRegistry(),
                stringRedisTemplate);
    }

    private TransformTaskServiceImpl service(TransformTaskRepository transformTaskRepository,
                                             FieldMappingRepository fieldMappingRepository) {
        return new TransformTaskServiceImpl(
                transformTaskRepository,
                mock(DataMappingRepository.class),
                fieldMappingRepository,
                mock(ApiRequestFieldRepository.class),
                mock(ApiResponseFieldRepository.class),
                mock(ApiRepository.class),
                mock(ApplicationRepository.class),
                mock(ModelRepository.class),
                mock(MappingRuleRepository.class),
                mock(MappingRuleConfigParser.class),
                mock(MappingRuleSkeletonProvider.class),
                mock(MappingModePluginRegistry.class),
                mock(StringRedisTemplate.class));
    }
}
