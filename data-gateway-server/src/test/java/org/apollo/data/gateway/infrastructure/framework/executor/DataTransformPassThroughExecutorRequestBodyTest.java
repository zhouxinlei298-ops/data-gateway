package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.CryptoContext;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithmFactory;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DataTransformPassThroughExecutorRequestBodyTest {

    @Test
    void setupRequestBodyFormatsDoesNotSetReEncryptBodyWhenReEncryptDisabled() {
        TestExecutor executor = new TestExecutor();
        TaskRpcRequest taskRequest = new TaskRpcRequest();
        TransformTask transformTask = new TransformTask().setRequestShouldReEncrypt(false);

        executor.setup(taskRequest, exchangeWithSourceBody(), transformTask);

        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL).getBodyType()).isEqualTo(SchemaFieldTypeEnum.STRING);
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.BODY).getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.RE_ENCRYPT)).isNull();
    }

    @Test
    void setupRequestBodyFormatsKeepsFullSourceDecryptBodyWhenRequestBodyWasMapped() {
        TestExecutor executor = new TestExecutor();
        TaskRpcRequest taskRequest = new TaskRpcRequest();
        TransformTask transformTask = new TransformTask().setRequestShouldReEncrypt(false);

        executor.setup(taskRequest, exchangeWithMappedBodyAndFullDecryptBody(), transformTask);

        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
                .isEqualTo(Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"));
        assertThat(taskRequest.getBody().getBody())
                .isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void setupRequestBodyFormatsKeepsRequestBodyDataTypeFromDecryptFilter() {
        TestExecutor executor = new TestExecutor();
        TaskRpcRequest taskRequest = new TaskRpcRequest();
        TransformTask transformTask = new TransformTask().setRequestShouldReEncrypt(false);

        executor.setup(taskRequest, exchangeWithMappedBodyAndRequestBodyDataDecryptBody(), transformTask);

        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
                .isEqualTo(Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"));
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBodyType())
                .isEqualTo(SchemaFieldTypeEnum.JSON);
    }

    @Test
    void setupRequestBodyFormatsSetsReEncryptBodyOnlyWithTargetEncryptedData() {
        TestExecutor executor = new TestExecutor();
        EncryptAlgorithmFactory encryptAlgorithmFactory = mock(EncryptAlgorithmFactory.class);
        EncryptAlgorithm<String> encryptAlgorithm = mock(EncryptAlgorithm.class);
        when(encryptAlgorithmFactory.<String>getAlgorithm("SM4")).thenReturn(encryptAlgorithm);
        when(encryptAlgorithm.encrypt(any(), any(CryptoContext.class))).thenReturn("target-encrypted-body");
        ReflectionTestUtils.setField(executor, "encryptAlgorithmFactory", encryptAlgorithmFactory);

        TaskRpcRequest taskRequest = new TaskRpcRequest();
        taskRequest.setTargetApplicationData(new ApplicationData().setCryptoType("SM4"));
        TransformTask transformTask = new TransformTask().setRequestShouldReEncrypt(true);

        executor.setup(taskRequest, exchangeWithSourceBody(), transformTask);

        RequestBodyData reEncryptBody = taskRequest.getBody(TaskBodyRoleEnum.RE_ENCRYPT);
        assertThat(reEncryptBody.getBody()).isEqualTo("target-encrypted-body");
        assertThat(reEncryptBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.STRING);
    }

    private static ServerApiDataExchange exchangeWithSourceBody() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("dataInfo", Map.of("id", "u-1")));
        RpcRequest rpcRequest = new RpcRequest();
        rpcRequest.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("original-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, rpcRequest);
        return exchange;
    }

    private static ServerApiDataExchange exchangeWithMappedBodyAndFullDecryptBody() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("id", "u-1"));
        RpcRequest rpcRequest = new RpcRequest();
        rpcRequest.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("original-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, rpcRequest);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"));
        return exchange;
    }

    private static ServerApiDataExchange exchangeWithMappedBodyAndRequestBodyDataDecryptBody() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("id", "u-1"));
        RpcRequest rpcRequest = new RpcRequest();
        rpcRequest.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("original-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY, rpcRequest);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                RequestBodyDataResolver.of(
                        Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"),
                        SchemaFieldTypeEnum.JSON));
        return exchange;
    }

    private static class TestExecutor extends AbstractDataTransformExecutor {

        void setup(TaskRpcRequest taskRequestData, ServerApiDataExchange exchange, TransformTask transformTask) {
        }

        @Override
        public TaskRpcRequest transformRequest(ServerApiDataExchange exchange,
                                               ApplicationAPIData applicationApiData,
                                               TransformTask transformTask) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object transformResponse(ServerApiDataExchange exchange,
                                        TaskResponseData taskResponseData,
                                        List<ResponseFieldData> responseSchemaFields) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataTransformEnum type() {
            return DataTransformEnum.PASS_THROUGH;
        }
    }
}
