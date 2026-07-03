package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransformTaskInstanceRpcResponseHandleApiFilterTest {

    @Test
    void filterMatchesEachResponseByTaskIdWhenResponsesArriveOutOfOrder() {
        TransformTaskInstanceRpcResponseHandleApiFilter filter = new TransformTaskInstanceRpcResponseHandleApiFilter();
        DataTransformExecutorFactory executorFactory = mock(DataTransformExecutorFactory.class);
        DataTransformExecutor executor = mock(DataTransformExecutor.class);
        when(executorFactory.getResponseExecutor(any())).thenReturn(executor);
        when(executor.transformResponse(any(), any(), any(), isNull()))
                .thenAnswer(invocation -> invocation.getArgument(2, TaskResponseData.class).getData());
        ReflectionTestUtils.setField(filter, "dataTransformExecutorFactory", executorFactory);

        TaskRpcInvocation firstInvocation = invocation("task-1");
        TaskRpcInvocation secondInvocation = invocation("task-2");
        TaskResponseData secondResponse = response("task-2", "response-2");
        TaskResponseData firstResponse = response("task-1", "response-1");

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST,
                List.of(firstInvocation, secondInvocation));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST,
                List.of(secondResponse, firstResponse));

        Object result = filter.filter(exchange, null).block();

        assertThat(result).isEqualTo(List.of("response-1", "response-2"));
    }

    @Test
    void filterUsesResponseFieldMappingExecutorWhenResponseTransformEnabled() {
        TransformTaskInstanceRpcResponseHandleApiFilter filter = new TransformTaskInstanceRpcResponseHandleApiFilter();
        DataTransformExecutorFactory executorFactory = mock(DataTransformExecutorFactory.class);
        DataTransformExecutor executor = mock(DataTransformExecutor.class);
        when(executorFactory.getResponseExecutor(any())).thenReturn(executor);

        TransformTask task = new TransformTask()
                .setTaskId("task-1")
                .setResponseTransform(true)
                .setResponseShouldReEncrypt(false);
        TaskResponseData responseData = response("task-1", Map.of("statusCode", "1"));
        List<ResponseFieldData> responseFields = List.of(responseField("status", "/status"));
        when(executor.transformResponse(any(), eq(task), eq(responseData), eq(responseFields)))
                .thenReturn(Map.of("status", "PAID"));

        TaskRpcInvocation invocation = new TaskRpcInvocation()
                .setTransformTask(task)
                .setTargetApiData(new ApiData()
                        .setResponseIsEncrypted(false)
                        .setResponseFields(responseFields))
                .setRpcRequest(new TaskRpcRequest());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST, List.of(invocation));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, List.of(responseData));
        ReflectionTestUtils.setField(filter, "dataTransformExecutorFactory", executorFactory);

        Object result = filter.filter(exchange, null).block();

        assertThat(result).isEqualTo(List.of(Map.of("status", "PAID")));
        verify(executor).transformResponse(exchange, task, responseData, responseFields);
    }

    @Test
    void filterResolvesResponseDataSchemaBeforeResponseTransform() {
        TransformTaskInstanceRpcResponseHandleApiFilter filter = new TransformTaskInstanceRpcResponseHandleApiFilter();
        DataTransformExecutorFactory executorFactory = mock(DataTransformExecutorFactory.class);
        DataTransformExecutor executor = mock(DataTransformExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);
        when(executorFactory.getResponseExecutor(any())).thenReturn(executor);

        TransformTask task = new TransformTask()
                .setTaskId("task-1")
                .setResponseTransform(true)
                .setResponseShouldReEncrypt(false);
        TaskResponseData responseData = response("task-1", Map.of("payload", Map.of("id", "u-1")));
        List<ResponseFieldData> responseFields = List.of(responseField("id", "/id"));
        when(dataSchemaDefinitionResolver.resolveBusinessResponseData("DATA_SCHEMA", responseData.getData()))
                .thenReturn(RequestBodyDataResolver.of(Map.of("id", "u-1"), SchemaFieldTypeEnum.JSON));
        when(executor.transformResponse(any(), eq(task), any(TaskResponseData.class), eq(responseFields)))
                .thenAnswer(invocation -> invocation.getArgument(2, TaskResponseData.class).getData());

        TaskRpcInvocation invocation = new TaskRpcInvocation()
                .setTransformTask(task)
                .setTargetApiData(new ApiData()
                        .setResponseIsEncrypted(false)
                        .setResponseDataSchema("DATA_SCHEMA")
                        .setResponseFields(responseFields))
                .setRpcRequest(new TaskRpcRequest());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST, List.of(invocation));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, List.of(responseData));
        ReflectionTestUtils.setField(filter, "dataTransformExecutorFactory", executorFactory);
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);

        Object result = filter.filter(exchange, null).block();

        assertThat(result).isEqualTo(List.of(Map.of("id", "u-1")));
        var responseCaptor = forClass(TaskResponseData.class);
        verify(executor).transformResponse(eq(exchange), eq(task), responseCaptor.capture(), eq(responseFields));
        assertThat(responseCaptor.getValue().getData()).isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void filterResolvesResponseDataSchemaBeforePassThroughResponse() {
        TransformTaskInstanceRpcResponseHandleApiFilter filter = new TransformTaskInstanceRpcResponseHandleApiFilter();
        DataTransformExecutorFactory executorFactory = mock(DataTransformExecutorFactory.class);
        DataTransformExecutor executor = mock(DataTransformExecutor.class);
        DataSchemaDefinitionResolver dataSchemaDefinitionResolver = mock(DataSchemaDefinitionResolver.class);
        when(executorFactory.getResponseExecutor(any())).thenReturn(executor);

        TransformTask task = new TransformTask()
                .setTaskId("task-1")
                .setResponseTransform(false)
                .setResponseShouldReEncrypt(false);
        TaskResponseData responseData = response("task-1", Map.of("payload", Map.of("id", "u-1")));
        when(dataSchemaDefinitionResolver.resolveBusinessResponseData("DATA_SCHEMA", responseData.getData()))
                .thenReturn(RequestBodyDataResolver.of(Map.of("id", "u-1"), SchemaFieldTypeEnum.JSON));
        when(executor.transformResponse(any(), eq(task), any(TaskResponseData.class), isNull()))
                .thenAnswer(invocation -> invocation.getArgument(2, TaskResponseData.class).getData());

        TaskRpcInvocation invocation = new TaskRpcInvocation()
                .setTransformTask(task)
                .setTargetApiData(new ApiData()
                        .setResponseIsEncrypted(false)
                        .setResponseDataSchema("DATA_SCHEMA"))
                .setRpcRequest(new TaskRpcRequest());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST, List.of(invocation));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST, List.of(responseData));
        ReflectionTestUtils.setField(filter, "dataTransformExecutorFactory", executorFactory);
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", dataSchemaDefinitionResolver);

        Object result = filter.filter(exchange, null).block();

        assertThat(result).isEqualTo(List.of(Map.of("id", "u-1")));
        var responseCaptor = forClass(TaskResponseData.class);
        verify(executor).transformResponse(eq(exchange), eq(task), responseCaptor.capture(), isNull());
        assertThat(responseCaptor.getValue().getData()).isEqualTo(Map.of("id", "u-1"));
    }

    private static TaskRpcInvocation invocation(String taskId) {
        return new TaskRpcInvocation()
                .setTransformTask(new TransformTask()
                .setTaskId(taskId)
                .setResponseTransform(false)
                .setResponseShouldReEncrypt(false))
                .setTargetApiData(new ApiData().setResponseIsEncrypted(false))
                .setRpcRequest(new TaskRpcRequest());
    }

    private static TaskResponseData response(String taskId, Object data) {
        TaskResponseData response = new TaskResponseData();
        response.setTaskId(taskId);
        response.setData(data);
        return response;
    }

    private static ResponseFieldData responseField(String fieldCode, String fieldPath) {
        return new ResponseFieldData()
                .setFieldCode(fieldCode)
                .setFieldPath(fieldPath)
                .setFieldType(SchemaFieldTypeEnum.STRING.getCode())
                .setRequired(false);
    }
}
