package org.apollo.data.gateway.infrastructure.framework.executor;

import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingRuleType;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanCompiler;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingPlanExecutor;
import org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashMap;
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

    @Test
    void transformRequestMapsCollectionObjectIdToTargetIdAndWrapsTargetSchema() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        mockRepositories(
                executor,
                new MappingPlanCompiler(),
                requestDataSchema(),
                List.of(
                        fieldMapping("/organizationList", "organizationList", SchemaFieldTypeEnum.ARRAY),
                        fieldMapping("/organizationList/objectId", "organizationList.id", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/type", "organizationList.type", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/typeName", "organizationList.typeName", SchemaFieldTypeEnum.STRING),
                        fieldMapping("/organizationList/name", "organizationList.name", SchemaFieldTypeEnum.STRING)));

        TransformTask transformTask = new TransformTask()
                .setTargetAppId("target-app")
                .setTargetModelCode("target-model")
                .setRequestMappingId(10L)
                .setRequestShouldReEncrypt(false);

        TaskRpcRequest taskRequest = executor.transformRequest(
                        exchangeWithUserDataInfoBody(),
                        new ApplicationAPIData(),
                        transformTask)
                .getRpcRequest();

        assertThat(taskRequest.getBody(TaskBodyRoleEnum.BODY).getBody())
                .isEqualTo(Map.of(
                        "dataInfo", Map.of(
                                "organizationList", List.of(Map.of(
                                        "id", "2061388105713852418",
                                        "type", "proprietor_unit",
                                        "typeName", "业主单位",
                                        "name", "乐清经济开发区投资发展有限公司")))));
        assertThat(taskRequest.getBody(TaskBodyRoleEnum.ORIGINAL_DECRYPT).getBody())
                .isEqualTo(fullUserDataInfoBody());
    }

    @Test
    void transformResponseUsesSavedResponseMappingPlanAndMappingPluginPipeline() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        when(fieldMappingRepository.listByMappingId(20L))
                .thenReturn(List.of(fieldMappingWithStaticDefault("/statusText", "status", "PAID")));
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", new MappingPlanCompiler());
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        TransformTask transformTask = new TransformTask()
                .setTaskName("订单同步")
                .setResponseMappingId(20L);
        TaskResponseData responseData = new TaskResponseData();
        responseData.setTaskId("task-1");
        responseData.setData(Map.of("statusText", ""));

        Object transformed = executor.transformResponse(
                exchange,
                transformTask,
                responseData,
                List.of(responseField("ignoredBySavedMapping", "/ignored")));

        assertThat(transformed).isEqualTo(Map.of("status", "PAID"));
        verify(fieldMappingRepository, times(1)).listByMappingId(20L);
    }

    @Test
    void transformResponseSupportsArrayBodyThroughMappingPluginPipeline() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        when(fieldMappingRepository.listByMappingId(21L))
                .thenReturn(List.of(fieldMapping("/statusText", "status")));
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", new MappingPlanCompiler());
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        TransformTask transformTask = new TransformTask()
                .setTaskName("订单同步")
                .setResponseMappingId(21L);
        TaskResponseData responseData = new TaskResponseData();
        responseData.setTaskId("task-1");
        responseData.setData(List.of(
                Map.of("statusText", "PAID"),
                Map.of("statusText", "PENDING")));

        Object transformed = executor.transformResponse(
                exchange,
                transformTask,
                responseData,
                List.of(responseField("ignoredBySavedMapping", "/ignored")));

        assertThat(transformed).isEqualTo(List.of(
                Map.of("status", "PAID"),
                Map.of("status", "PENDING")));
    }

    @Test
    void transformResponseAppliesValueMappingFromSavedFieldMapping() {
        DataTransformFieldMappingExecutor executor = new DataTransformFieldMappingExecutor();
        FieldMappingRepository fieldMappingRepository = mock(FieldMappingRepository.class);
        when(fieldMappingRepository.listByMappingId(22L))
                .thenReturn(List.of(fieldMapping("/statusCode", "status")
                        .setMappingMode("VALUE_MAPPING")
                        .setValueMappingId(99L)
                        .setValueMapping(Map.of("1", "PAID", "0", "PENDING"))));
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", new MappingPlanCompiler());
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());

        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(new RequestDataParam(), null, null);
        TransformTask transformTask = new TransformTask()
                .setTaskName("订单同步")
                .setResponseMappingId(22L);
        TaskResponseData responseData = new TaskResponseData();
        responseData.setTaskId("task-1");
        responseData.setData(Map.of("statusCode", "1"));

        Object transformed = executor.transformResponse(
                exchange,
                transformTask,
                responseData,
                List.of(responseField("ignoredBySavedMapping", "/ignored")));

        assertThat(transformed).isEqualTo(Map.of("status", "PAID"));
    }

    private static void mockRepositories(DataTransformFieldMappingExecutor executor) {
        mockRepositories(executor, new MappingPlanCompiler());
    }

    private static void mockRepositories(DataTransformFieldMappingExecutor executor, MappingPlanCompiler mappingPlanCompiler) {
        mockRepositories(executor, mappingPlanCompiler, null, List.of(fieldMapping("id", "targetId")));
    }

    private static void mockRepositories(DataTransformFieldMappingExecutor executor,
                                         MappingPlanCompiler mappingPlanCompiler,
                                         String requestDataDefinition,
                                         List<FieldMapping> fieldMappings) {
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
                        .setRequestMethod("POST")
                        .setRequestDataDefinition(requestDataDefinition));
        when(fieldMappingRepository.listByMappingId(10L))
                .thenReturn(fieldMappings);

        ReflectionTestUtils.setField(executor, "applicationRepository", applicationRepository);
        ReflectionTestUtils.setField(executor, "apiRepository", apiRepository);
        ReflectionTestUtils.setField(executor, "fieldMappingRepository", fieldMappingRepository);
        ReflectionTestUtils.setField(executor, "mappingPlanCompiler", mappingPlanCompiler);
        ReflectionTestUtils.setField(executor, "mappingPlanExecutor", new MappingPlanExecutor());
        ReflectionTestUtils.setField(executor, "dataSchemaDefinitionResolver", new GeneralDataSchemaDefinitionResolver());
    }

    private static FieldMapping fieldMapping(String sourcePath, String targetCode) {
        return fieldMapping(sourcePath, targetCode, SchemaFieldTypeEnum.STRING);
    }

    private static FieldMapping fieldMapping(String sourcePath, String targetCode, SchemaFieldTypeEnum targetType) {
        return new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath(sourcePath))
                .setTargetField(new ApiRequestField()
                        .setFieldCode(targetCode)
                        .setFieldType(targetType.getCode())
                        .setRequired(true));
    }

    private static FieldMapping fieldMappingWithStaticDefault(String sourcePath, String targetCode, String defaultValue) {
        return fieldMapping(sourcePath, targetCode)
                .setMappingMode("SOURCE_VALUE")
                .setDefaultRuleId(1L)
                .setDefaultRule(new MappingRule()
                        .setRuleType(MappingRuleType.DEFAULT.name())
                        .setRuleConfig("{\"type\":\"STATIC\",\"value\":\"" + defaultValue + "\"}"));
    }

    private static ResponseFieldData responseField(String fieldCode, String fieldPath) {
        return new ResponseFieldData()
                .setFieldCode(fieldCode)
                .setFieldPath(fieldPath)
                .setFieldType(SchemaFieldTypeEnum.STRING.getCode())
                .setRequired(false);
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

    private static DefaultServerApiDataExchange exchangeWithUserDataInfoBody() {
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                new RequestDataParam().setParam("raw-encrypted-param"), null, null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_SCHEMA_DATA_BODY,
                RequestBodyDataResolver.of(userDataInfo(), SchemaFieldTypeEnum.JSON));
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY,
                RequestBodyDataResolver.of(fullUserDataInfoBody(), SchemaFieldTypeEnum.JSON));
        return exchange;
    }

    private static Map<String, Object> fullUserDataInfoBody() {
        return Map.of("dataInfo", userDataInfo());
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
}
