package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutor;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransformTaskInstanceRpcResponseHandleApiFilterTest {

    @Test
    void filterMatchesEachResponseByTaskIdWhenResponsesArriveOutOfOrder() {
        TransformTaskInstanceRpcResponseHandleApiFilter filter = new TransformTaskInstanceRpcResponseHandleApiFilter();
        DataTransformExecutorFactory executorFactory = mock(DataTransformExecutorFactory.class);
        DataTransformExecutor executor = mock(DataTransformExecutor.class);
        when(executorFactory.getResponseExecutor(any())).thenReturn(executor);
        when(executor.transformResponse(any(), any(), isNull()))
                .thenAnswer(invocation -> invocation.getArgument(1, TaskResponseData.class).getData());
        ReflectionTestUtils.setField(filter, "dataTransformExecutorFactory", executorFactory);

        TaskRpcRequest firstRequest = request("task-1");
        TaskRpcRequest secondRequest = request("task-2");
        TaskResponseData secondResponse = response("task-2", "response-2");
        TaskResponseData firstResponse = response("task-1", "response-1");

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_TARGET_REQUEST_DATA_LIST,
                List.of(firstRequest, secondRequest));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_CURRENT_CLIENT_RESPONSE_DATA_LIST,
                List.of(secondResponse, firstResponse));

        Object result = filter.filter(exchange, null).block();

        assertThat(result).isEqualTo(List.of("response-1", "response-2"));
    }

    private static TaskRpcRequest request(String taskId) {
        TaskRpcRequest request = new TaskRpcRequest();
        request.setTransformTask(new TransformTask()
                .setTaskId(taskId)
                .setResponseTransform(false)
                .setResponseShouldReEncrypt(false));
        request.setTargetApiData(new ApiData().setResponseIsEncrypted(false));
        return request;
    }

    private static TaskResponseData response(String taskId, Object data) {
        TaskResponseData response = new TaskResponseData();
        response.setTaskId(taskId);
        response.setData(data);
        return response;
    }
}
