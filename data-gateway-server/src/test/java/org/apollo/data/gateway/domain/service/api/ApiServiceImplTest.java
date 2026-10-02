package org.apollo.data.gateway.domain.service.api;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.lock.annotation.DistributedLock;
import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.importsupport.ImportLockFailureStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ApiServiceImplTest {

    @BeforeEach
    void setUpTenantContext() {
        RequestLocalContextHolder.setTenantId("tenant-1");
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
                .setAppName("源应用"));
        return new ApiServiceImpl(
                apiRepository,
                mock(ApiHeaderRepository.class),
                mock(ApiRequestFieldRepository.class),
                mock(ApiResponseFieldRepository.class),
                applicationRepository,
                mock(TransformTaskRepository.class),
                mock(ModelScopeRefreshService.class));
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

    @Test
    void importLockAnnotationCoversTenantScopedApiImport() throws Exception {
        DistributedLock importLock = ApiServiceImpl.class
                .getDeclaredMethod("importExcel", MultipartFile.class, String.class)
                .getAnnotation(DistributedLock.class);

        assertThat(importLock).isNotNull();
        assertThat(importLock.name()).isEqualTo("api-import");
        assertThat(importLock.keys()).containsExactly(
                "T(com.github.sparkzxl.core.context.RequestLocalContextHolder).getTenantId()");
        assertThat(importLock.expire()).isEqualTo(360_000L);
        assertThat(importLock.failureStrategy()).isEqualTo(ImportLockFailureStrategy.class);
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
                mock(TransformTaskRepository.class), mock(ModelScopeRefreshService.class));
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
