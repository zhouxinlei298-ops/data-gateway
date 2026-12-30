package org.apollo.data.gateway.domain.service.task;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.service.mapping.SchemaRuleBindingService;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.DataMappingRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link TransformTaskExcelImporter} 拆分与批量装载后的行为守护：
 * 导入方式分派与默认值、基础数据批量装载的缺失报错文案、落库委托。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransformTaskExcelImporterTest {

    private static final String TENANT_ID = "T1";

    private static final String IMPORT_JSON = """
            [{"taskName":"任务A","sourceAppType":"appA","sourceModelCode":"m1","targetAppType":"appB","targetModelCode":"m2",
              "requestTransform":false,"responseTransform":false,"requestShouldReEncrypt":false,"responseShouldReEncrypt":false,
              "targetParamRuleSchema":"{}","status":1,"maxRetries":0}]
            """;

    @Mock
    private TransformTaskRepository transformTaskRepository;
    @Mock
    private DataMappingRepository dataMappingRepository;
    @Mock
    private FieldMappingRepository fieldMappingRepository;
    @Mock
    private ApiRequestFieldRepository apiRequestFieldRepository;
    @Mock
    private ApiResponseFieldRepository apiResponseFieldRepository;
    @Mock
    private ApplicationRepository applicationRepository;
    @Mock
    private ModelRepository modelRepository;
    @Mock
    private ApiRepository apiRepository;
    @Mock
    private TransformTaskMutationSupport mutationSupport;

    private TransformTaskExcelImporter importer;

    @BeforeEach
    void setUp() {
        importer = new TransformTaskExcelImporter(transformTaskRepository, dataMappingRepository,
                fieldMappingRepository, apiRequestFieldRepository, apiResponseFieldRepository,
                applicationRepository, modelRepository, apiRepository, mutationSupport, mock(SchemaRuleBindingService.class));
        RequestLocalContextHolder.setTenantId(TENANT_ID);
        when(transformTaskRepository.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of());
        when(transformTaskRepository.list()).thenReturn(List.of());
        stubBasicData();
    }

    @AfterEach
    void tearDown() {
        RequestLocalContextHolder.remove();
    }

    private void stubBasicData() {
        Application sourceApp = new Application().setAppType("appA").setAppId("A1").setAppName("应用A");
        Application targetApp = new Application().setAppType("appB").setAppId("B1").setAppName("应用B");
        when(applicationRepository.listByAppTypeList(anyList())).thenReturn(List.of(sourceApp, targetApp));
        Model sourceModel = new Model().setType("appA").setCode("m1").setName("模型A");
        Model targetModel = new Model().setType("appB").setCode("m2").setName("模型B");
        when(modelRepository.listByCodes(anyCollection())).thenReturn(List.of(sourceModel, targetModel));
        Api sourceApi = new Api().setId(1001L).setAppId("A1").setModelCode("m1").setApiRole("SOURCE");
        Api targetApi = new Api().setId(2002L).setAppId("B1").setModelCode("m2").setApiRole("TARGET");
        when(apiRepository.listByAppIdAndModelCodeIn(anyCollection(), anyCollection()))
                .thenReturn(List.of(sourceApi, targetApi));
        when(mutationSupport.currentImportUser()).thenReturn("tester");
    }

    private MockMultipartFile importFile() {
        return new MockMultipartFile("file", "tasks.json", "application/json",
                IMPORT_JSON.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void blankImportModeDefaultsToUpdateCoverAndSavesCoveredTask() throws IOException {
        Boolean result = importer.importExcel(importFile(), null);

        assertThat(result).isTrue();
        ArgumentCaptor<List<TransformTask>> taskCaptor = ArgumentCaptor.forClass(List.class);
        verify(transformTaskRepository).saveOrUpdateBatch(taskCaptor.capture());
        List<TransformTask> savedTasks = taskCaptor.getValue();
        assertThat(savedTasks).hasSize(1);
        TransformTask savedTask = savedTasks.get(0);
        assertThat(savedTask.getTenantId()).isEqualTo(TENANT_ID);
        assertThat(savedTask.getSourceAppId()).isEqualTo("A1");
        assertThat(savedTask.getSourceApiId()).isEqualTo(1001L);
        assertThat(savedTask.getTargetApiId()).isEqualTo(2002L);
        assertThat(savedTask.getStatus()).isEqualTo(Boolean.TRUE);
        assertThat(savedTask.getMaxRetries()).isEqualTo(0);
        verify(dataMappingRepository, never()).saveBatch(anyList());
        verify(fieldMappingRepository, never()).saveBatch(anyList());
    }

    @Test
    void fullCoverModeDispatchesFullImport() throws IOException {
        Boolean result = importer.importExcel(importFile(), "FULL_COVER");

        assertThat(result).isTrue();
        verify(transformTaskRepository).deleteByTenantId(TENANT_ID);
        verify(dataMappingRepository).deleteByTenantId(TENANT_ID);
        verify(fieldMappingRepository).deleteByTenantId(TENANT_ID);
    }

    @Test
    void invalidImportModeIsRejectedWithoutSaving() {
        assertThatThrownBy(() -> importer.importExcel(importFile(), "WRONG"))
                .isInstanceOf(com.github.sparkzxl.core.support.ArgumentException.class)
                .hasMessage("导入方式不正确");
        verify(transformTaskRepository, never()).saveOrUpdateBatch(anyList());
    }

    @Test
    void missingModelIsRejectedWithTaskLabel() {
        when(modelRepository.listByCodes(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> importer.importExcel(importFile(), null))
                .isInstanceOf(com.github.sparkzxl.core.support.ArgumentException.class)
                .hasMessage("第1条任务[任务A]源数据模型不存在");
        verify(transformTaskRepository, never()).saveOrUpdateBatch(anyList());
    }

    @Test
    void missingApplicationIsRejectedWithTaskLabel() {
        when(applicationRepository.listByAppTypeList(anyList())).thenReturn(List.of());

        assertThatThrownBy(() -> importer.importExcel(importFile(), null))
                .isInstanceOf(com.github.sparkzxl.core.support.ArgumentException.class)
                .hasMessage("第1条任务[任务A]源应用不存在");
    }

    @Test
    void fieldKeysAreBatchLoadedOnceInsteadOfPerTask() throws IOException {
        when(mutationSupport.hasText(any(String.class))).thenReturn(true);
        when(apiRequestFieldRepository.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenReturn(List.of(
                new org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField()
                        .setId(11L).setApiId(1001L).setFieldPath("/src/a"),
                new org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField()
                        .setId(22L).setApiId(2002L).setFieldPath("/tgt/b")));
        String jsonWithMappings = """
                [{"taskName":"任务A","sourceAppType":"appA","sourceModelCode":"m1","targetAppType":"appB","targetModelCode":"m2",
                  "requestTransform":true,"responseTransform":false,"requestShouldReEncrypt":false,"responseShouldReEncrypt":false,
                  "targetParamRuleSchema":"{}","status":true,"maxRetries":0,
                  "requestDataMapping":{"modelCode":"MA","mappingName":"请求映射","mappingType":"REQUEST","status":1},
                  "requestFieldMappingList":[{"sourceFieldPath":"/src/a","targetFieldPath":"/tgt/b","mappingMode":"SOURCE_VALUE"}]}]
                """;
        MockMultipartFile file = new MockMultipartFile("file", "tasks.json", "application/json",
                jsonWithMappings.getBytes(StandardCharsets.UTF_8));

        Boolean result = importer.importExcel(file, null);

        assertThat(result).isTrue();
        // 请求字段定位键批量解析一次（消除逐任务循环查库）；响应关闭时不触发响应字段查询
        verify(apiRequestFieldRepository, times(1)).list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        verify(apiResponseFieldRepository, never()).list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        verify(mutationSupport, never()).resolveTaskApis(any(), any(), any(), any());
        verify(mutationSupport, never()).resolveApiModel(any(), any(), any());
    }
}
