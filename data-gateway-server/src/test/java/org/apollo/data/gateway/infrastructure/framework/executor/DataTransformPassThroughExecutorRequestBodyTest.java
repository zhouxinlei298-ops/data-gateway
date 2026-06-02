package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.CryptoContext;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithmFactory;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskResponseData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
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
        TaskRequest taskRequest = new TaskRequest();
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
        TaskRequest taskRequest = new TaskRequest();
        TransformTask transformTask = new TransformTask().setRequestShouldReEncrypt(false);

        executor.setup(taskRequest, exchangeWithMappedBodyAndFullDecryptBody(), transformTask);

        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
                .isEqualTo(Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"));
        assertThat(taskRequest.getBody().getBody())
                .isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void setupRequestBodyFormatsSetsReEncryptBodyOnlyWithTargetEncryptedData() {
        TestExecutor executor = new TestExecutor();
        EncryptAlgorithmFactory encryptAlgorithmFactory = mock(EncryptAlgorithmFactory.class);
        EncryptAlgorithm<String> encryptAlgorithm = mock(EncryptAlgorithm.class);
        when(encryptAlgorithmFactory.<String>getAlgorithm("SM4")).thenReturn(encryptAlgorithm);
        when(encryptAlgorithm.encrypt(any(), any(CryptoContext.class))).thenReturn("target-encrypted-body");
        ReflectionTestUtils.setField(executor, "encryptAlgorithmFactory", encryptAlgorithmFactory);

        TaskRequest taskRequest = new TaskRequest();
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
        Request request = new Request();
        request.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("original-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
        return exchange;
    }

    private static ServerApiDataExchange exchangeWithMappedBodyAndFullDecryptBody() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("id", "u-1"));
        Request request = new Request();
        request.setBody(bodyData);

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("original-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA, request);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                Map.of("dataInfo", Map.of("id", "u-1"), "timestamp", "2026-05-29"));
        return exchange;
    }

    private static class TestExecutor extends AbstractDataTransformExecutor {

        void setup(TaskRequest taskRequestData, ServerApiDataExchange exchange, TransformTask transformTask) {
            setupRequestBodyFormats(taskRequestData, exchange, transformTask);
        }

        @Override
        public TaskRequest transformRequest(ServerApiDataExchange exchange,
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
