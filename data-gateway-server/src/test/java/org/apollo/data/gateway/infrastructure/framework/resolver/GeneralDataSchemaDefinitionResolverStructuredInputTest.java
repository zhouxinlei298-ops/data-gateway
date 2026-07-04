package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.github.sparkzxl.core.json.JsonUtils;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseDataSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeneralDataSchemaDefinitionResolverStructuredInputTest {

    @Test
    void resolveRequestDataNormalizesResolvedJsonStringBody() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();

        RequestBodyData result = resolver.resolveSourceRequestDataSchema(requestDataSchema(), Map.of("dataInfo", "{\"id\":\"u-1\"}"));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(result.getBody()).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) result.getBody();
        assertThat(body).containsEntry("id", "u-1");
    }

    @Test
    void resolveRequestDataSupportsFlatRootRequestDataSchema() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        RequestSchemaDefinition flatSchema = RequestSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .description("平铺请求参数")
                .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                .property("id", RequestSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("用户ID")
                        .required(true)
                        .build())
                .property("name", RequestSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("用户名")
                        .required(true)
                        .build())
                .build();

        RequestBodyData result = resolver.resolveSourceRequestDataSchema(
                JsonUtils.getJson().toJson(flatSchema),
                Map.of("id", "u-1", "name", "张三"));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(result.getBody()).isEqualTo(Map.of("id", "u-1", "name", "张三"));
    }

    @Test
    void resolveRequestDataUsesWholeRequestDataWhenSchemaIsBlank() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();

        RequestBodyData result = resolver.resolveSourceRequestDataSchema("", Map.of("id", "u-1"));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(result.getBody()).isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void resolveBusinessResponseDataUsesWholeResponseDataWhenSchemaIsBlank() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();

        RequestBodyData result = resolver.resolveBusinessResponseData("", List.of(Map.of("id", "u-1")));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON_ARRAY);
        assertThat(result.getBody()).isEqualTo(List.of(Map.of("id", "u-1")));
    }

    @Test
    void resolveBusinessResponseDataExtractsResponseDataRoleField() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ResponseSchemaDefinition responseDataSchema = ResponseSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .property("payload", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.JSON)
                        .xRole(ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode())
                        .build())
                .build();

        RequestBodyData result = resolver.resolveBusinessResponseData(
                JsonUtils.getJson().toJson(responseDataSchema),
                Map.of("payload", "{\"id\":\"u-1\"}"));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(result.getBody()).isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void resolveBusinessResponseDataUsesWholeDataWhenRootIsResponseDataRole() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ResponseSchemaDefinition responseDataSchema = ResponseSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.JSON_ARRAY)
                .xRole(ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode())
                .build();

        RequestBodyData result = resolver.resolveBusinessResponseData(
                JsonUtils.getJson().toJson(responseDataSchema),
                List.of(Map.of("id", "u-1")));

        assertThat(result.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON_ARRAY);
        assertThat(result.getBody()).isEqualTo(List.of(Map.of("id", "u-1")));
    }

    @Test
    void resolveBusinessResponseDataFailsWhenSchemaHasNoResponseDataRole() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ResponseSchemaDefinition responseDataSchema = ResponseSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .property("payload", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.JSON)
                        .build())
                .build();

        assertThatThrownBy(() -> resolver.resolveBusinessResponseData(
                JsonUtils.getJson().toJson(responseDataSchema),
                Map.of("payload", Map.of("id", "u-1"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("x-role=response_data");
    }

    @Test
    void resolveTargetRequestDataReadsRequestDataParamAsStructuredBean() {
        EnvironmentVariableRepository environmentVariableRepository = mock(EnvironmentVariableRepository.class);
        when(environmentVariableRepository.listByAppId("target-app")).thenReturn(List.of());

        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ReflectionTestUtils.setField(resolver, "environmentVariableRepository", environmentVariableRepository);
        resolver.init();

        RequestDataParam requestDataParam = new RequestDataParam()
                .setAppId("source-app")
                .setCode("customer.create")
                .setParam("{\"id\":\"u-1\"}");
        TaskRpcInvocation invocation = new TaskRpcInvocation()
                .setTransformTask(new TransformTask().setTargetAppId("target-app"))
                .setRpcRequest(new TaskRpcRequest());

        Map<String, Object> result = resolver.resolveTargetRequestData(schema(), requestDataParam, invocation);

        assertThat(result).containsEntry("appId", "source-app")
                .containsEntry("code", "customer.create")
                .containsEntry("param", "{\"id\":\"u-1\"}");
        verify(environmentVariableRepository).listByAppId("target-app");
    }

    @Test
    void resolveTargetRequestDataCachesEnvironmentVariablesInExchange() {
        EnvironmentVariableRepository environmentVariableRepository = mock(EnvironmentVariableRepository.class);
        when(environmentVariableRepository.listByAppId("target-app"))
                .thenReturn(List.of(new EnvironmentVariable()
                        .setVariableKey("appKey")
                        .setVariableValue("key-1")));

        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ReflectionTestUtils.setField(resolver, "environmentVariableRepository", environmentVariableRepository);
        resolver.init();

        RequestDataParam requestDataParam = new RequestDataParam();
        TaskRpcInvocation invocation = new TaskRpcInvocation()
                .setTransformTask(new TransformTask().setTargetAppId("target-app"))
                .setRpcRequest(new TaskRpcRequest());
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(requestDataParam, null, null);

        Map<String, Object> first = resolver.resolveTargetRequestData(environmentSchema(), requestDataParam, invocation, exchange);
        Map<String, Object> second = resolver.resolveTargetRequestData(environmentSchema(), requestDataParam, invocation, exchange);

        assertThat(first).containsEntry("appKey", "key-1");
        assertThat(second).containsEntry("appKey", "key-1");
        verify(environmentVariableRepository, times(1)).listByAppId("target-app");
    }

    @Test
    void cacheKeyDoesNotCollapseKnownHashCollisionStrings() {
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();

        String first = ReflectionTestUtils.invokeMethod(resolver, "cacheKey", "Aa");
        String second = ReflectionTestUtils.invokeMethod(resolver, "cacheKey", "BB");

        assertThat(first).isNotEqualTo(second);
    }

    private static String schema() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "appId": {
                      "type": "STRING",
                      "datasource": "request_param"
                    },
                    "code": {
                      "type": "STRING",
                      "datasource": "request_param"
                    },
                    "param": {
                      "type": "STRING",
                      "datasource": "request_param"
                    }
                  }
                }
                """;
    }

    private static String requestDataSchema() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "dataInfo": {
                      "type": "JSON",
                      "required": true,
                      "x-role": "request_data"
                    }
                  }
                }
                """;
    }

    private static String environmentSchema() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "appKey": {
                      "type": "STRING",
                      "datasource": "environment_variable"
                    }
                  }
                }
                """;
    }
}
