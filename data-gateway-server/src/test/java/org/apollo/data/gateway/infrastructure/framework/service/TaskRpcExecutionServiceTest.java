package org.apollo.data.gateway.infrastructure.framework.service;

import com.github.sparkzxl.core.base.result.R;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskInstanceDocument;
import org.apollo.data.gateway.infrastructure.framework.datasource.DataSourceFactory;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcExecutor;
import org.apollo.data.gateway.infrastructure.framework.datasource.RpcResponse;
import org.apollo.data.gateway.infrastructure.framework.datasource.mapping.HttpStatement;
import org.apollo.data.gateway.infrastructure.framework.enums.HttpCommandType;
import org.apollo.data.gateway.infrastructure.framework.enums.RpcTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.gateway.common.enums.TaskStatusEnum;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskRpcExecutionServiceTest {

    @Test
    void prepareRpcRequestKeepsJsonObjectPayloadAsMap() {
        TaskRpcExecutionService service = new TaskRpcExecutionService();

        Mono<?> preparedRequest = ReflectionTestUtils.invokeMethod(service, "prepareRpcRequest",
                "{\"X-Trace\":\"trace-1\"}", "{\"id\":\"u-1\"}", HttpCommandType.POST, "https://target.example/users");

        StepVerifier.create(preparedRequest)
                .assertNext(prepared -> {
                    assertThat(ReflectionTestUtils.getField(prepared, "headerMap"))
                            .isEqualTo(Map.of("X-Trace", "trace-1"));
                    assertThat(ReflectionTestUtils.getField(prepared, "payload"))
                            .isEqualTo(Map.of("id", "u-1"));
                })
                .verifyComplete();
    }

    @Test
    void prepareRpcRequestKeepsJsonArrayPayloadAsList() {
        TaskRpcExecutionService service = new TaskRpcExecutionService();

        Mono<?> preparedRequest = ReflectionTestUtils.invokeMethod(service, "prepareRpcRequest",
                "{}", "[{\"id\":\"u-1\"}]", HttpCommandType.POST, "https://target.example/users");

        StepVerifier.create(preparedRequest)
                .assertNext(prepared -> assertThat(ReflectionTestUtils.getField(prepared, "payload"))
                        .isEqualTo(List.of(Map.of("id", "u-1"))))
                .verifyComplete();
    }

    @Test
    void prepareRpcRequestKeepsJsonStringPayloadAsRawString() {
        TaskRpcExecutionService service = new TaskRpcExecutionService();

        Mono<?> preparedRequest = ReflectionTestUtils.invokeMethod(service, "prepareRpcRequest",
                "{}", "\"cipher-text\"", HttpCommandType.POST, "https://target.example/users");

        StepVerifier.create(preparedRequest)
                .assertNext(prepared -> assertThat(ReflectionTestUtils.getField(prepared, "payload"))
                        .isEqualTo("cipher-text"))
                .verifyComplete();
    }

    @Test
    void executeUsesStructuredRpcResponseWithoutParsingRawBodyAgain() {
        DataSourceFactory dataSourceFactory = mock(DataSourceFactory.class);
        RpcExecutor executor = mock(RpcExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);
        when(dataSourceFactory.getExecutor(RpcTypeEnum.HTTP)).thenReturn(executor);

        String rawBody = "{\"success\":true,\"data\":{\"id\":\"u-1\"}}";
        Map<String, Object> bodyMap = Map.of("success", true, "data", Map.of("id", "u-1"));
        when(executor.execForResponse(anyString(), any(HttpStatement.class), any(), any(Object.class)))
                .thenReturn(Mono.just(new RpcResponse(rawBody, bodyMap)));
        when(dataSchemaDefinitionResolver.resolveResponseResult(eq("response-schema"), eq(bodyMap)))
                .thenReturn(R.success(Map.of("id", "u-1")));

        TaskRpcExecutionService service = new TaskRpcExecutionService();
        ReflectionTestUtils.setField(service, "dataSourceFactory", dataSourceFactory);
        ReflectionTestUtils.setField(service, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);

        TransformTaskInstanceDocument instance = new TransformTaskInstanceDocument()
                .setTaskId("task-1")
                .setRpcType("http")
                .setRequestMethod("POST")
                .setRequestUrl("https://target.example/users")
                .setRequestHeaders("{\"X-Trace\":\"trace-1\"}")
                .setTargetData("{\"id\":\"u-1\"}")
                .setTargetAppName("target-app")
                .setTargetModelCode("user")
                .setTargetModelName("User")
                .setTargetResponseStructureDefinition("response-schema");

        TaskRpcExecutionService.TaskExecutionOutcome outcome = service.execute(instance, "127.0.0.1").block();

        assertThat(outcome).isNotNull();
        assertThat(outcome.taskLog().getResponseBody()).isEqualTo(rawBody);
        assertThat(outcome.result().success()).isTrue();
        assertThat(instance.getStatus()).isEqualTo(TaskStatusEnum.SUCCESS.getCode());
        verify(dataSchemaDefinitionResolver).resolveResponseResult("response-schema", bodyMap);
        verify(executor).execForResponse(eq("target-app"), any(HttpStatement.class), any(), any(Object.class));
    }
}
