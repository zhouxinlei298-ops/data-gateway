package org.apollo.data.gateway.domain.service.api;

import org.apollo.data.gateway.domain.model.dto.api.ApiSaveDTO;
import org.apollo.data.gateway.domain.repository.api.ApiHeaderRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.api.ApiRequestFieldRepository;
import org.apollo.data.gateway.domain.repository.api.ApiResponseFieldRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.application.Application;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiServiceImplTest {

    @Test
    void saveNormalizesTargetOnlyFieldsForSourceApi() {
        ApiRepository apiRepository = mock(ApiRepository.class);
        when(apiRepository.count(any())).thenReturn(0L);
        when(apiRepository.save(any(Api.class))).thenReturn(true);
        ApiServiceImpl service = service(apiRepository);

        service.save(baseSaveDto(ApiRoleEnum.SOURCE.getCode())
                .setRequestDataSchema("BODY")
                .setRequestIsEncrypted(true)
                .setResponseResultRuleSchema("DIRECT")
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
        assertThat(savedApi.getResponseResultRuleSchema()).isNull();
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
                .setResponseResultRuleSchema("DIRECT")
                .setResponseDataSchema("DATA")
                .setResponseIsEncrypted(true)
                .setRequestExample("{\"source\":true}")
                .setResponseExample("{\"target\":true}"));

        ArgumentCaptor<Api> apiCaptor = ArgumentCaptor.forClass(Api.class);
        verify(apiRepository).save(apiCaptor.capture());
        Api savedApi = apiCaptor.getValue();
        assertThat(savedApi.getRequestIsEncrypted()).isFalse();
        assertThat(savedApi.getRequestDataSchema()).isNull();
        assertThat(savedApi.getRequestExample()).isNull();
        assertThat(savedApi.getResponseIsEncrypted()).isTrue();
        assertThat(savedApi.getResponseResultRuleSchema()).isEqualTo("DIRECT");
        assertThat(savedApi.getResponseDataSchema()).isEqualTo("DATA");
        assertThat(savedApi.getResponseExample()).isEqualTo("{\"target\":true}");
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
}
