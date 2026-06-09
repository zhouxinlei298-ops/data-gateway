package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataTransformFieldMappingExecutorTest {

    @Test
    void transformRequestKeepsFullSourceDecryptBodyAndMappedTargetBody() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        mockRepositories(executor);

        DefaultServerApiDataExchange exchange = exchangeWithMappedBodyAndFullDecryptBody();
        TransformTask transformTask = new TransformTask()
                .setTargetAppId("target-app")
                .setTargetModelCode("target-model")
                .setRequestMappingId(10L)
                .setRequestShouldReEncrypt(false);

        TaskRpcInvocation invocation = executor.transformRequest(exchange, new ApplicationAPIData(), transformTask);
        TaskRpcRequest taskRequest = invocation.getRpcRequest();

        assertThat(invocation.getTransformTask()).isSameAs(transformTask);
        assertThat(invocation.getTargetApplicationData().getAppId()).isEqualTo("target-app");
        assertThat(invocation.getTargetApiData().getApiPath()).isEqualTo("/users");
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL).getBody())
                .isEqualTo("raw-encrypted-param");
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
                .isEqualTo(Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-30"));
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.BODY).getBody())
                .isEqualTo(Map.of("targetId", "u-1"));
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.RE_ENCRYPT)).isNull();
    }

    @Test
    void transformRequestCachesCompiledMappingPlanWithinSameExchange() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        MappingPlanCompiler compiler = spy(new MappingPlanCompiler());
        mockRepositories(executor, compiler);

        DefaultServerApiDataExchange exchange = exchangeWithMappedBodyAndFullDecryptBody();
        TransformTask transformTask = new TransformTask()
                .setTargetAppId("target-app")
                .setTargetModelCode("target-model")
                .setRequestMappingId(10L)
                .setRequestShouldReEncrypt(false);

        executor.transformRequest(exchange, new ApplicationAPIData(), transformTask);
        executor.transformRequest(exchange, new ApplicationAPIData(), transformTask);

        verify(compiler, times(1)).compile(eq(10L), anyList());
    }

    private static void mockRepositories(DataTransformFieldMappingExecutor executor) {
        mockRepositories(executor, new MappingPlanCompiler());
    }

    private static void mockRepositories(DataTransformFieldMappingExecutor executor, MappingPlanCompiler mappingPlanCompiler) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);

        when(applicationRepository.getApplicationDataByAppId("target-app"))
                .thenReturn(new ApplicationData()
                        .setAppId("target-app")
                        .setEndpoint("https://target.example"));
        when(apiRepository.getApiDataByModelCode("target-app", "target-model"))
                .thenReturn(new ApiData()
                        .setApiPath("/users")
                        .setRequestMethod("POST"));
        when(fieldMappingRepository.listByMappingId(10L))
                .thenReturn(List.of(fieldMapping("id", "targetId")));

        ReflectionTestUtils.setField(executor, "applicationRepository", applicationRepository);
        ReflectionTestUtils.setField(executor, "apiRepository", apiRepository);
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", mappingPlanCompiler);
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());
    }

    private static FieldMapping fieldMapping(String sourcePath, String targetCode) {
        return new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath(sourcePath))
                .setTargetField(new ApiRequestField()
                        .setFieldCode(targetCode)
                        .setFieldType(SchemaFieldTypeEnum.STRING.getCode())
                        .setRequired(true));
    }

    private static DefaultServerApiDataExchange exchangeWithMappedBodyAndFullDecryptBody() {
        RequestBodyData sourceBody = RequestBodyDataResolver.of(Map.of("id", "u-1"), SchemaFieldTypeEnum.JSON);

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("raw-encrypted-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, sourceBody);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                RequestBodyDataResolver.of(
                        Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-30"),
                        SchemaFieldTypeEnum.JSON));
        return exchange;
    }
}
