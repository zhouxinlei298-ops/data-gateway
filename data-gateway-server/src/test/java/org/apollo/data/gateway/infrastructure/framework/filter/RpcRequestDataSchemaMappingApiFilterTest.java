package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.entity.api.Api;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.domain.repository.task.TransformTaskRepository;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.enums.ApiRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformExecutorFactory;
import org.apollo.data.gateway.infrastructure.framework.executor.DataTransformFieldMappingExecutor;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.data.gateway.infrastructure.framework.workflow.WorkflowTaskNodeExecutionService;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RpcRequestDataSchemaMappingApiFilterTest {

    @Test
    void filterParsesJsonObjectStringBodyEvenWhenBodyTypeIsString() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
        bodyData.setBody("""
                {
                  "dataInfo": {
                    "id": "u-1"
                  }
                }
                """);
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        RequestBodyData sourceDecryptBody = RequestBodyDataResolver.normalizeBody(bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, sourceDecryptBody);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataSchema(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        RequestBodyData decryptBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        assertThat(decryptBody).isSameAs(sourceDecryptBody);
        assertThat(decryptBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        RequestBodyData processedBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedBody.getBody()).isInstanceOf(Map.class);
    }

    @Test
    void filterNormalizesResolvedRequestBodyData() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(Map.of("dataInfo", "{\"id\":\"u-1\"}"));

        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(null, null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, bodyData);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataSchema(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        RequestBodyData processedBodyData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedBodyData.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(processedBodyData.getBody()).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> processedBody = (Map<String, Object>) processedBodyData.getBody();
        assertThat(processedBody).containsEntry("id", "u-1");
    }

    @Test
    void filterCreatesRequestWrapperFromDecryptBodyOnce() {
        RequestDataSchemaMappingApiFilter filter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(filter, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());

        RequestBodyData decryptBody = RequestBodyDataResolver.normalizeBody("""
                {
                  "dataInfo": {
                    "id": "u-1"
                  }
                }
                """, SchemaFieldTypeEnum.STRING);

        CountingExchange exchange = new CountingExchange();
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY, decryptBody);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData().setApi(new Api().setRequestDataSchema(requestDataDefinition())));

        StepVerifier.create(filter.filter(exchange, currentExchange -> Mono.just("done")))
                .expectNext("done")
                .verifyComplete();

        assertThat(exchange.attributes.putCount(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY)).isOne();
        RequestBodyData processedBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(processedBody.getBody()).isEqualTo(Map.of("id", "u-1"));
    }

    @Test
    void schemaAndTransformFiltersMapCollectionObjectIdToTargetId() {
        GeneralDataSchemaDefinitionResolver resolver = resolver();
        RequestDataSchemaMappingApiFilter schemaFilter = new RequestDataSchemaMappingApiFilter();
        ReflectionTestUtils.setField(schemaFilter, "dataSchemaDefinitionResolver", resolver);

        DataTransformFieldMappingExecutor fieldMappingExecutor = fieldMappingExecutor(resolver);
        TransformTaskInstanceCreateApiFilter transformTaskFilter = new TransformTaskInstanceCreateApiFilter();
        ReflectionTestUtils.setField(transformTaskFilter, "transformTaskRepository", transformTaskRepository());
        ReflectionTestUtils.setField(transformTaskFilter, "dataTransformExecutorFactory",
                new DataTransformExecutorFactory(List.of(fieldMappingExecutor)));
        ReflectionTestUtils.setField(transformTaskFilter, "dataSchemaDefinitionResolver", resolver);
        ReflectionTestUtils.setField(transformTaskFilter, "workflowTaskNodeExecutionService",
                mock(WorkflowTaskNodeExecutionService.class));

        ServerApiDataExchange exchange = exchangeWithFullDataInfoBody();

        StepVerifier.create(schemaFilter.filter(exchange,
                        currentExchange -> transformTaskFilter.filter(currentExchange, nextExchange -> Mono.just("done"))))
                .expectNext("done")
                .verifyComplete();

        RequestBodyData schemaBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY);
        assertThat(schemaBody.getBody()).isEqualTo(userDataInfo());

        List<TaskRpcInvocation> invocations = exchange.getAttribute(GatewayConstant.GATEWAY_CURRENT_TASK_RPC_INVOCATION_LIST);
        assertThat(invocations).hasSize(1);
        assertThat(invocations.get(0).getRpcRequest().getBody(TaskBodyRoleEnum.BODY).getBody())
                .isEqualTo(Map.of(
                        "organizationList", List.of(Map.of(
                                "id", "2061388105713852418",
                                "type", "proprietor_unit",
                                "typeName", "业主单位",
                                "name", "乐清经济开发区投资发展有限公司"))));
    }

    private static String requestDataDefinition() {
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

    private static ServerApiDataExchange exchangeWithFullDataInfoBody() {
        ServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam()
                        .setAppId("source-app")
                        .setCode("user.sync")
                        .setParam("raw-encrypted-param"),
                null,
                null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                RequestBodyDataResolver.of(Map.of("dataInfo", userDataInfo()), SchemaFieldTypeEnum.JSON));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA,
                new ApplicationAPIData()
                        .setApplicationData(new ApplicationData().setAppId("source-app"))
                        .setApi(new Api().setRequestDataSchema(requestDataDefinition())));
        return exchange;
    }

    private static Map<String, Object> userDataInfo() {
        Map<String, Object> dataInfo = new LinkedHashMap<>();
        dataInfo.put("id", "2061388366171742209");
        dataInfo.put("userCode", "62a7a9c42d5f4d9fa562cba4ebefc12a");
        dataInfo.put("username", "18358157307");
        dataInfo.put("name", "黄旭磊");
        dataInfo.put("phoneNumber", "******");
        dataInfo.put("status", true);
        dataInfo.put("organizationList", List.of(Map.of(
                "id", "913303827420145833",
                "type", "proprietor_unit",
                "typeName", "业主单位",
                "name", "乐清经济开发区投资发展有限公司",
                "objectId", "2061388105713852418")));
        return dataInfo;
    }

    private static GeneralDataSchemaDefinitionResolver resolver() {
        EnvironmentVariableRepository environmentVariableRepository = mock(EnvironmentVariableRepository.class);
        when(environmentVariableRepository.listByAppId("target-app")).thenReturn(List.of());
        GeneralDataSchemaDefinitionResolver resolver = new GeneralDataSchemaDefinitionResolver();
        ReflectionTestUtils.setField(resolver, "environmentVariableRepository", environmentVariableRepository);
        resolver.init();
        return resolver;
    }

    private static DataTransformFieldMappingExecutor fieldMappingExecutor(GeneralDataSchemaDefinitionResolver resolver) {
        ApplicationRepository applicationRepository = mock(ApplicationRepository.class);
        ApiRepository apiRepository = mock(ApiRepository.class);
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);

        when(applicationRepository.getApplicationDataByAppId("target-app"))
                .thenReturn(new ApplicationData()
                        .setAppId("target-app")
                        .setEndpoint("https://target.example"));
        when(apiRepository.getApiDataByModelCode("target-app", "target-model"))
                .thenReturn(new ApiData()
                        .setApiRole(ApiRoleEnum.TARGET.getCode())
                        .setApiName("target-user-sync")
                        .setApiPath("/users")
                        .setRequestMethod("POST")
                        .setRequestDataSchema(requestDataDefinition())
                        .setResponseResultRuleSchema(responseResultRuleSchema()));
        when(fieldMappingRepository.listByMappingId(10L))
                .thenReturn(List.of(
                        fieldMapping("/organizationList", "organizationList", SchemaFieldTypeEnum.ARRAY),
                        fieldMapping("/organizationList/objectId", "organizationList.id", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/type", "organizationList.type", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/typeName", "organizationList.typeName", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/name", "organizationList.name", SchemaFieldTypeEnum.STRING)));

        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        ReflectionTestUtils.setField(executor, "applicationRepository", applicationRepository);
        ReflectionTestUtils.setField(executor, "apiRepository", apiRepository);
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", new MappingPlanCompiler());
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());
        return executor;
    }

    private static TransformTaskRepository transformTaskRepository() {
        TransformTaskRepository transformTaskRepository = mock(TransformTaskRepository.class);
        when(transformTaskRepository.listByAppIdAndModelCode("source-app", "user.sync"))
                .thenReturn(List.of(new TransformTask()
                        .setTenantId("tenant-1")
                        .setTaskId("task-1")
                        .setTaskName("用户同步")
                        .setSourceModelCode("user.sync")
                        .setTargetAppId("target-app")
                        .setTargetModelCode("target-model")
                        .setTargetParamRuleSchema(requestStructureDefinition())
                        .setRequestTransform(true)
                        .setRequestMappingId(10L)
                        .setRequestShouldReEncrypt(false)
                        .setMaxRetries(0)));
        return transformTaskRepository;
    }

    private static FieldMapping fieldMapping(String sourcePath, String targetCode, SchemaFieldTypeEnum targetType) {
        return new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath(sourcePath))
                .setTargetField(new ApiRequestField()
                        .setFieldCode(targetCode)
                        .setFieldType(targetType.getCode())
                        .setRequired(true));
    }

    private static String requestStructureDefinition() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "dataInfo": {
                      "type": "STRING",
                      "datasource": "transform_task"
                    }
                  }
                }
                """;
    }

    private static String responseResultRuleSchema() {
        return """
                {
                  "type": "OBJECT",
                  "properties": {
                    "data": {
                      "type": "JSON",
                      "x-role": "result_data"
                    }
                  }
                }
                """;
    }

    private static final class CountingExchange extends DefaultServerApiDataExchange {

        private final CountingAttributes attributes = new CountingAttributes();

        private CountingExchange() {
            super(null, null, null);
        }

        @Override
        public Map<String, Object> getAttributes() {
            return attributes;
        }
    }

    private static final class CountingAttributes extends ConcurrentHashMap<String, Object> {

        private final Map<String, Integer> putCounts = new ConcurrentHashMap<>();

        @Override
        public Object put(String key, Object value) {
            putCounts.merge(key, 1, Integer::sum);
            return super.put(key, value);
        }

        void resetPutCount(String key) {
            putCounts.remove(key);
        }

        int putCount(String key) {
            return putCounts.getOrDefault(key, 0);
        }
    }
}
