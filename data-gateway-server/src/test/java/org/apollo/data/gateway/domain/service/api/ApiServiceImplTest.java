package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiUpdateDTO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.service.mapping.SchemaRuleBindingService;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.api.ModelRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTaskNodeRepository;
import org.apollo.data.gateway.domain.repository.workflow.WorkflowTriggerRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.api.Model;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockFailureStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class ApiServiceImplTest {

    @BeforeEach
    void setUpTenantContext() {
        RequestLocalContextHolder.setTenantId("tenant-1");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(
                        new com.baomidou.mybatisplus.core.MybatisConfiguration(), "api-test"),
                Api.class);
    }

    @AfterEach
    void clearTenantContext() {
        RequestLocalContextHolder.remove();
    }

    private static ApiServiceImpl service(ApiRepository apiRepository) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app")
                .setAppType("SOURCE_APP")
                .setAppName("源应用")
                .setTenantId("tenant-1"));
        ModelRepository modelRepository = mock(ModelRepository.class);
        when(modelRepository.getByCode(any(), any())).thenReturn(new Model());
        return new ApiServiceImpl(
                apiRepository,
                mock(ApiHeaderRepository.class),
                mock(ApiRequestFieldRepository.class),
                mock(ApiResponseFieldRepository.class),
                applicationRepository,
                mock(TransformTaskRepository.class),
                mock(ModelScopeRefreshService.class),
                modelRepository,
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class), mock(SchemaRuleBindingService.class));
    }

    private static ApiSaveDTO baseSaveDto(String apiRole) {
        return new ApiSaveDTO()
                .setAppId("source-app")
                .setModelCode("order")
                .setApiName("订单接口")
                .setApiPath("/order")
                .setApiType("CREATE")
                .setApiRole(apiRole)
                .setRpcType("http")
                .setRequestMethod("POST")
                .setRequestFormat("JSON")
                .setAuthType(0)
                .setRateLimit(100)
                .setStatus(true);
    }

    @Test
    void saveNormalizesTargetOnlyFieldsForSourceApi() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.count(any())).thenReturn(0L);
        when(apiRepository.save(any(Api.class))).thenReturn(true);
        ApiServiceImpl service = service(apiRepository);

        service.save(baseSaveDto(ApiRoleEnum.SOURCE.getCode())
                .setRequestDataSchema("BODY")
                .setRequestIsEncrypted(true)
                .setResponseResultSchema("DIRECT")
                .setResponseDataSchema("DATA")
                .setResponseIsEncrypted(true)
                .setRequestExample("{\"source\":true}")
                .setResponseExample("{\"target\":true}"));

        ArgumentCaptor<Api> apiCaptor = ArgumentCaptor.forClass(Api.class);
        verify(apiRepository).save(apiCaptor.capture());
        Api savedApi = apiCaptor.getValue();
        assertThat(savedApi.getRequestIsEncrypted()).isTrue();
        assertThat(savedApi.getRequestDataSchema()).isEqualTo("BODY");
        assertThat(savedApi.getRequestExample()).isEqualTo("{\"source\":true}");
        assertThat(savedApi.getResponseIsEncrypted()).isFalse();
        assertThat(savedApi.getResponseResultSchema()).isNull();
        assertThat(savedApi.getResponseDataSchema()).isNull();
        assertThat(savedApi.getResponseExample()).isNull();
    }

    @Test
    void saveNormalizesSourceOnlyFieldsForTargetApi() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.count(any())).thenReturn(0L);
        when(apiRepository.save(any(Api.class))).thenReturn(true);
        ApiServiceImpl service = service(apiRepository);

        service.save(baseSaveDto(ApiRoleEnum.TARGET.getCode())
                .setRequestDataSchema("BODY")
                .setRequestIsEncrypted(true)
                .setResponseResultSchema("DIRECT")
                .setResponseDataSchema("DATA")
                .setResponseIsEncrypted(true)
                .setRequestExample("{\"source\":true}")
                .setResponseExample("{\"target\":true}"));

        ArgumentCaptor<Api> apiCaptor = ArgumentCaptor.forClass(Api.class);
        verify(apiRepository).save(apiCaptor.capture());
        Api savedApi = apiCaptor.getValue();
        assertThat(savedApi.getRequestIsEncrypted()).isFalse();
        assertThat(savedApi.getRequestDataSchema()).isEqualTo("BODY");
        assertThat(savedApi.getRequestExample()).isNull();
        assertThat(savedApi.getResponseIsEncrypted()).isTrue();
        assertThat(savedApi.getResponseResultSchema()).isEqualTo("DIRECT");
        assertThat(savedApi.getResponseDataSchema()).isEqualTo("DATA");
        assertThat(savedApi.getResponseExample()).isEqualTo("{\"target\":true}");
    }

    @Test
    void saveAllowsTargetApiWithoutRequestDataSchema() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.count(any())).thenReturn(0L);
        when(apiRepository.save(any(Api.class))).thenReturn(true);
        ApiServiceImpl service = service(apiRepository);

        service.save(baseSaveDto(ApiRoleEnum.TARGET.getCode())
                .setResponseResultSchema("DIRECT")
                .setResponseIsEncrypted(true));

        ArgumentCaptor<Api> apiCaptor = ArgumentCaptor.forClass(Api.class);
        verify(apiRepository).save(apiCaptor.capture());
        assertThat(apiCaptor.getValue().getRequestDataSchema()).isNull();
    }

    /**
     * 应用ID是数据面路由与模型范围的关联键，修改接口不允许变更appId。
     */
    @Test
    void updateRejectsAppIdChange() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        ApiServiceImpl service = service(apiRepository);

        assertThatThrownBy(() -> service.updateById(baseUpdateDto().setAppId("other-app")))
                .hasMessageContaining("应用ID不允许修改");

        verify(apiRepository, never()).update(any(Api.class), any());
    }

    /**
     * 指向不存在的模型的API不允许保存或更新，避免模型范围静默失联。
     */
    @Test
    void updateRejectsMissingModelCode() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        ModelRepository modelRepository = mock(ModelRepository.class);
        when(modelRepository.getByCode(any(), any())).thenReturn(null);
        ApiServiceImpl service = service(apiRepository, modelRepository);

        assertThatThrownBy(() -> service.updateById(baseUpdateDto()))
                .hasMessageContaining("数据模型");
    }

    /**
     * rpcType必须为合法枚举值，任意字符串不得落库。
     */
    @Test
    void updateRejectsInvalidRpcType() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        ApiServiceImpl service = service(apiRepository);

        assertThatThrownBy(() -> service.updateById(baseUpdateDto().setRpcType("ftp")))
                .hasMessageContaining("RPC类型非法");
    }

    /**
     * appId与modelCode均未变化时查重排除自身，更新正常执行；无事务上下文时缓存同步失效兜底。
     */
    @Test
    void updatePassesWithUnchangedAppIdAndModelCode() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        when(apiRepository.count(any())).thenReturn(0L);
        when(apiRepository.update(any(Api.class), any())).thenReturn(true);
        ApiServiceImpl service = service(apiRepository);

        boolean updated = service.updateById(baseUpdateDto());

        assertThat(updated).isTrue();
        // 单测无Spring事务同步上下文，缓存失效走同步兜底分支；有事务时由afterCommit延迟执行
        verify(apiRepository).clearApiDataCache(55L);
    }

    private static Api originalSourceApi() {
        return new Api().setId(55L)
                .setAppId("source-app")
                .setAppType("SOURCE_APP")
                .setModelCode("order")
                .setApiRole(ApiRoleEnum.SOURCE.getCode())
                .setTenantId("tenant-1");
    }

    private static ApiUpdateDTO baseUpdateDto() {
        return new ApiUpdateDTO()
                .setId(55L)
                .setAppId("source-app")
                .setModelCode("order")
                .setApiName("订单接口")
                .setApiPath("/order")
                .setApiType("CREATE")
                .setApiRole(ApiRoleEnum.SOURCE.getCode())
                .setRpcType("http")
                .setRequestMethod("POST")
                .setRequestFormat("JSON")
                .setAuthType(0)
                .setRateLimit(100)
                .setStatus(true)
                .setRequestIsEncrypted(true);
    }

    private static ApiServiceImpl service(ApiRepository apiRepository, ModelRepository modelRepository) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app")
                .setAppType("SOURCE_APP")
                .setAppName("源应用")
                .setTenantId("tenant-1"));
        return new ApiServiceImpl(
                apiRepository,
                mock(ApiHeaderRepository.class),
                mock(ApiRequestFieldRepository.class),
                mock(ApiResponseFieldRepository.class),
                applicationRepository,
                mock(TransformTaskRepository.class),
                mock(ModelScopeRefreshService.class),
                modelRepository,
                mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class), mock(SchemaRuleBindingService.class));
    }

    /**
     * 被转换任务引用的API不允许删除。
     */
    @Test
    void deleteRejectsWhenReferencedByTransformTask() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.count(any())).thenReturn(1L);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        ApiServiceImpl service = service(apiRepository, transformTaskRepository,
                workflowTaskNodeRepository, workflowTriggerRepository);

        assertThatThrownBy(() -> service.deleteById(55L))
                .hasMessageContaining("不允许删除");

        verify(apiRepository, never()).removeById(any());
    }

    /**
     * 被工作流节点按模型编码引用的API同样不允许删除。
     */
    @Test
    void deleteRejectsWhenReferencedByWorkflowNode() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.count(any())).thenReturn(0L);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        when(workflowTaskNodeRepository.count(any())).thenReturn(1L);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        ApiServiceImpl service = service(apiRepository, transformTaskRepository,
                workflowTaskNodeRepository, workflowTriggerRepository);

        assertThatThrownBy(() -> service.deleteById(55L))
                .hasMessageContaining("不允许删除");

        verify(apiRepository, never()).removeById(any());
    }

    /**
     * 被工作流触发器引用的API不允许删除。
     */
    @Test
    void deleteRejectsWhenReferencedByWorkflowTrigger() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.count(any())).thenReturn(0L);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        when(workflowTaskNodeRepository.count(any())).thenReturn(0L);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        when(workflowTriggerRepository.count(any())).thenReturn(1L);
        ApiServiceImpl service = service(apiRepository, transformTaskRepository,
                workflowTaskNodeRepository, workflowTriggerRepository);

        assertThatThrownBy(() -> service.deleteById(55L))
                .hasMessageContaining("不允许删除");

        verify(apiRepository, never()).removeById(any());
    }

    /**
     * 无任何任务/工作流引用时允许删除，无事务上下文时缓存同步失效兜底。
     */
    @Test
    void deletePassesWhenNotReferenced() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.count(any())).thenReturn(0L);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        when(workflowTaskNodeRepository.count(any())).thenReturn(0L);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        when(workflowTriggerRepository.count(any())).thenReturn(0L);
        when(apiRepository.removeById(55L)).thenReturn(true);
        ApiServiceImpl service = service(apiRepository, transformTaskRepository,
                workflowTaskNodeRepository, workflowTriggerRepository);

        boolean removed = service.deleteById(55L);

        assertThat(removed).isTrue();
        // 删除后不再回查数据库：使用删除前快照 tenantId/appId/modelCode 直接按键清理
        verify(apiRepository).clearApiDataCache("tenant-1", "source-app", "order");
        verify(apiRepository, never()).clearApiDataCache(anyLong());
        verify(apiRepository, never()).clearApiDataCacheByTenantId(any());
    }

    /**
     * 更新时工作流节点按模型编码引用同样拦截模型编码变更。
     */
    @Test
    void updateRejectsModelCodeChangeWhenReferencedByWorkflowNode() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.getById(55L)).thenReturn(originalSourceApi());
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.count(any())).thenReturn(0L);
        WorkflowTaskNodeRepository workflowTaskNodeRepository = mock(WorkflowTaskNodeRepository.class);
        when(workflowTaskNodeRepository.count(any())).thenReturn(1L);
        WorkflowTriggerRepository workflowTriggerRepository = mock(WorkflowTriggerRepository.class);
        ApiServiceImpl service = service(apiRepository, transformTaskRepository,
                workflowTaskNodeRepository, workflowTriggerRepository);

        assertThatThrownBy(() -> service.updateById(baseUpdateDto().setModelCode("order-v2")))
                .hasMessageContaining("不允许修改模型编码");
    }

    private static ApiServiceImpl service(ApiRepository apiRepository,
                                          TransformTaskRepository transformTaskRepository,
                                          WorkflowTaskNodeRepository workflowTaskNodeRepository,
                                          WorkflowTriggerRepository workflowTriggerRepository) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        lenient().when(applicationRepository.getByAppId("source-app")).thenReturn(new Application()
                .setAppId("source-app").setAppType("SOURCE_APP").setAppName("源应用").setTenantId("tenant-1"));
        ModelRepository modelRepository = mock(ModelRepository.class);
        lenient().when(modelRepository.getByCode(any(), any())).thenReturn(new Model());
        return new ApiServiceImpl(apiRepository, mock(ApiHeaderRepository.class),
                mock(ApiRequestFieldRepository.class), mock(ApiResponseFieldRepository.class),
                applicationRepository, transformTaskRepository, mock(ModelScopeRefreshService.class),
                modelRepository, workflowTaskNodeRepository, workflowTriggerRepository,
                mock(SchemaRuleBindingService.class));
    }

    @Test
    void importRejectsInvalidModeBeforeChangingTenantData() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApiServiceImpl service = importService(apiRepository);

        assertThatThrownBy(() -> service.importExcel(importFile("[]"), "INVALID"))
                .hasMessageContaining("导入方式不正确");

        verify(apiRepository, never()).deleteByTenantId(any());
        verify(apiRepository, never()).saveOrUpdateBatch(any());
    }

    @Test
    void fullCoverImportRejectsEmptyFileBeforeDeletingTenantData() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApiServiceImpl service = importService(apiRepository);

        assertThatThrownBy(() -> service.importExcel(importFile("[]"), "FULL_COVER"))
                .hasMessageContaining("导入数据不能为空");

        verify(apiRepository, never()).deleteByTenantId(any());
        verify(apiRepository, never()).saveBatch(any());
    }

    @Test
    void missingImportModeDefaultsToUpdateCoverInsteadOfTenantWipe() throws Exception {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        ApiServiceImpl service = importService(apiRepository);

        service.importExcel(importFile(updateImportJson()), null);

        verify(apiRepository, never()).deleteByTenantId(any());
        verify(apiRepository).saveOrUpdateBatch(any());
    }

    @Test
    void updateCoverImportPreservesMatchedApiAndFieldIdsWithBatchLoading() throws Exception {
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApiHeaderRepository headerRepository = mock(ApiHeaderRepository.class);
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository responseFieldRepository = mock(ApiResponseFieldRepository.class);
        when(apiRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new Api().setId(55L).setAppId("source-app").setModelCode("order")
                        .setApiRole(ApiRoleEnum.SOURCE.getCode())));
        when(headerRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiHeader().setId(80L).setApiId(55L).setHeaderKey("X-Tenant")));
        when(requestFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiRequestField().setId(90L).setApiId(55L).setFieldPath("$.id")));
        when(responseFieldRepository.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                new ApiResponseField().setId(95L).setApiId(55L).setFieldPath("$.result")));
        ApiServiceImpl service = importService(apiRepository, headerRepository,
                requestFieldRepository, responseFieldRepository);

        service.importExcel(importFile(updateImportJson()), "UPDATE_COVER");

        verify(apiRepository).list(any(LambdaQueryWrapper.class));
        verify(headerRepository).list(any(LambdaQueryWrapper.class));
        verify(requestFieldRepository).list(any(LambdaQueryWrapper.class));
        verify(responseFieldRepository).list(any(LambdaQueryWrapper.class));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Api>> apiCaptor = ArgumentCaptor.forClass(List.class);
        verify(apiRepository).saveOrUpdateBatch(apiCaptor.capture());
        assertThat(apiCaptor.getValue().get(0).getId()).isEqualTo(55L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ApiHeader>> headerCaptor = ArgumentCaptor.forClass(List.class);
        verify(headerRepository).saveOrUpdateBatch(headerCaptor.capture());
        assertThat(headerCaptor.getValue().get(0).getId()).isEqualTo(80L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ApiRequestField>> requestFieldCaptor = ArgumentCaptor.forClass(List.class);
        verify(requestFieldRepository).saveOrUpdateBatch(requestFieldCaptor.capture());
        assertThat(requestFieldCaptor.getValue().get(0).getId()).isEqualTo(90L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ApiResponseField>> responseFieldCaptor = ArgumentCaptor.forClass(List.class);
        verify(responseFieldRepository).saveOrUpdateBatch(responseFieldCaptor.capture());
        assertThat(responseFieldCaptor.getValue().get(0).getId()).isEqualTo(95L);
    }

    /**
     * 全量覆盖导入物理删除旧 API 且导入使用新雪花 ID，三张子表必须先按租户清理，避免孤儿数据。
     */
    @Test
    void fullCoverImportDeletesTenantChildTablesBeforeImporting() throws Exception {
        ApiRepository apiRepository = mock(ApiRepository.class);
        ApiHeaderRepository headerRepository = mock(ApiHeaderRepository.class);
        ApiRequestFieldRepository requestFieldRepository = mock(ApiRequestFieldRepository.class);
        ApiResponseFieldRepository responseFieldRepository = mock(ApiResponseFieldRepository.class);
        ApiServiceImpl service = importService(apiRepository, headerRepository,
                requestFieldRepository, responseFieldRepository);

        service.importExcel(importFile(updateImportJson()), "FULL_COVER");

        InOrder inOrder = inOrder(headerRepository, requestFieldRepository,
                responseFieldRepository, apiRepository);
        inOrder.verify(headerRepository).deleteByTenantId("tenant-1");
        inOrder.verify(requestFieldRepository).deleteByTenantId("tenant-1");
        inOrder.verify(responseFieldRepository).deleteByTenantId("tenant-1");
        inOrder.verify(apiRepository).deleteByTenantId("tenant-1");
        verify(apiRepository).saveBatch(any());
        verify(headerRepository).saveBatch(any());
        verify(requestFieldRepository).saveBatch(any());
        verify(responseFieldRepository).saveBatch(any());
    }

    @Test
    void importLockAnnotationCoversTenantScopedApiImport() throws Exception {
        DistributedLock importLock = ApiServiceImpl.class
                .getDeclaredMethod("importExcel", MultipartFile.class, String.class)
                .getAnnotation(DistributedLock.class);

        assertThat(importLock).isNotNull();
        assertThat(importLock.name()).isEqualTo("api-write");
        assertThat(importLock.keys()).containsExactly(
                "T(org.apollo.data.gateway.infrastructure.framework.lock.ManagementLockKeys).apiKey(T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId())");
        assertThat(importLock.expire()).isEqualTo(360_000L);
        assertThat(importLock.acquireTimeout()).isEqualTo(3_000L);
        assertThat(importLock.failureStrategy()).isEqualTo(ManagementLockFailureStrategy.class);
    }

    private static ApiServiceImpl importService(ApiRepository apiRepository) {
        return importService(apiRepository, mock(ApiHeaderRepository.class),
                mock(ApiRequestFieldRepository.class), mock(ApiResponseFieldRepository.class));
    }

    private static ApiServiceImpl importService(ApiRepository apiRepository,
                                                ApiHeaderRepository headerRepository,
                                                ApiRequestFieldRepository requestFieldRepository,
                                                ApiResponseFieldRepository responseFieldRepository) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        when(applicationRepository.listByAppTypeList(any())).thenReturn(List.of(
                new Application().setAppId("source-app").setAppType("SOURCE_APP").setAppName("源应用")));
        return new ApiServiceImpl(apiRepository, headerRepository, requestFieldRepository,
                responseFieldRepository, applicationRepository,
                mock(TransformTaskRepository.class), mock(ModelScopeRefreshService.class),
                mock(ModelRepository.class), mock(WorkflowTaskNodeRepository.class),
                mock(WorkflowTriggerRepository.class), mock(SchemaRuleBindingService.class));
    }

    private static MockMultipartFile importFile(String content) {
        return new MockMultipartFile(
                "file", "api-config.json", "application/json", content.getBytes(StandardCharsets.UTF_8));
    }

    private static String updateImportJson() {
        return """
                [{
                  "appType": "SOURCE_APP",
                  "modelCode": "order",
                  "apiName": "订单接口",
                  "apiPath": "/order",
                  "apiType": "CREATE",
                  "apiRole": "SOURCE",
                  "requestIsEncrypted": false,
                  "responseIsEncrypted": false,
                  "rpcType": "http",
                  "requestMethod": "POST",
                  "requestFormat": "JSON",
                  "authType": 0,
                  "rateLimit": 100,
                  "status": true,
                  "headers": [{"headerKey": "X-Tenant", "headerValue": "tenant-1"}],
                  "requestFields": [{"fieldPath": "$.id", "fieldName": "ID", "fieldType": "STRING", "required": true}],
                  "responseFields": [{"fieldPath": "$.result", "fieldName": "结果", "fieldType": "STRING"}]
                }]
                """;
    }
}
