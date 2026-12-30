package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestDataParam;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcInvocation;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRpcRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.GeneralDataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 内置模板必须保留迁移前的解析行为。夹具取自 2026-12-28 的 13 条 sys_dict.data_value
 * 和 sys_api.response_result_schema 中 104 条字典外记录的唯一取值。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
class SchemaRuleEquivalenceTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String MAPPED = "{\"id\":\"mapped\"}";
    private static JsonNode legacy;
    private static Map<String, SchemaRuleBuiltinCatalog.Entry> templates;

    @BeforeAll
    static void loadDefinitions() throws IOException {
        try (var source = SchemaRuleEquivalenceTest.class.getResourceAsStream("/schema-rule/legacy-definitions.json")) {
            legacy = JSON.readTree(source);
        }
        templates = SchemaRuleBuiltinCatalog.render().stream()
                .collect(Collectors.toMap(SchemaRuleBuiltinCatalog.Entry::code, Function.identity()));
    }

    @Test
    void catalogIncludesAllDictionaryTemplatesAndBothAdditionalTemplates() {
        assertThat(templates).hasSize(15);
        assertThat(templates.values()).filteredOn(entry -> entry.dictCode() != null).hasSize(13);
    }

    @ParameterizedTest
    @CsvSource({
            "REQUEST_DATA.WRAP_KEY.DATA_INFO, request_schema_dataInfo",
            "REQUEST_DATA.WRAP_KEY.DATA_LIST, request_schema_dataList",
            "REQUEST_DATA.WHOLE.JSON, request_schema_json",
            "REQUEST_DATA.WHOLE.JSON_ARRAY, request_schema_json_array"
    })
    void requestTemplatesPreserveTheOriginalDataDefinition(String code, String dictCode) throws IOException {
        var entry = templates.get(code);
        assertThat(entry.dictCode()).isEqualTo(dictCode);
        assertThat(JSON.readValue(entry.definition(), RequestSchemaDefinition.class))
                .isEqualTo(JSON.treeToValue(legacy.required(dictCode), RequestSchemaDefinition.class));
    }

    @ParameterizedTest
    @CsvSource({
            "RESPONSE_RESULT.STATUS_CODE.GENERAL, response_schema_quota",
            "RESPONSE_RESULT.STATUS_CODE.GENERAL_REQUIRED_MESSAGE,",
            "RESPONSE_RESULT.STATUS_CODE.PINMING, response_schema_pinming",
            "RESPONSE_RESULT.STATUS_CODE.GTXD, response_schema_gtxd",
            "RESPONSE_RESULT.STATUS_CODE.ZHENGCAIYUN, response_schema_ zhengcaiyun",
            "RESPONSE_RESULT.MATCH_VALUE.FINANCIAL, response_schema_financial",
            "RESPONSE_DATA.WHOLE.JSON, response_data_schema_json",
            "RESPONSE_DATA.WHOLE.JSON_ARRAY, response_data_schema_json_array"
    })
    void responseTemplatesPreserveDefinitionsAndFallbackOrder(String code, String dictCode) throws IOException {
        var entry = templates.get(code);
        assertThat(entry.dictCode()).isEqualTo(dictCode);
        String source = dictCode == null ? "GENERAL_REQUIRED_MESSAGE" : dictCode;
        var expected = JSON.treeToValue(legacy.required(source), ResponseSchemaDefinition.class);
        var actual = JSON.readValue(entry.definition(), ResponseSchemaDefinition.class);
        assertThat(actual).isEqualTo(expected);
        if (expected.getProperties() != null) {
            // Map 相等性不比较顺序，同一个角色的候选字段却是按声明顺序取首个非空值。
            assertThat(fieldsByRole(actual)).isEqualTo(fieldsByRole(expected));
        }
    }

    private Map<String, List<String>> fieldsByRole(ResponseSchemaDefinition definition) {
        return definition.getProperties().entrySet().stream().collect(Collectors.groupingBy(
                field -> field.getValue().getXRole(), Collectors.mapping(Map.Entry::getKey, Collectors.toList())));
    }

    @Test
    void additionalExtractionTemplateReadsOnlyTheOptionalDataField() {
        var entry = templates.get("RESPONSE_DATA.EXTRACT_FIELD.DATA");
        assertThat(entry.dictCode()).isNull();
        var resolver = new GeneralDataSchemaDefinitionResolver();
        var payload = Map.of("id", "customer");
        assertThat(resolver.resolveResponseData(entry.definition(), Map.of("data", payload, "other", 1)).getBody())
                .isEqualTo(payload);
        assertThat(resolver.resolveResponseData(entry.definition(), Map.of()).getBody()).isNull();
    }

    @Test
    void standardEnvelopeOmitsTheThreeUnavailableRequestParameters() throws IOException {
        var entry = templates.get("TARGET_PARAM_RULE.ENVELOPE_FORWARD.STANDARD");
        assertThat(entry.dictCode()).isEqualTo("target_request_schema_normal");
        assertEnvelope(entry, List.of("sign", "timestamp", "nonce"), Map.of("code", "customer.create", "param", MAPPED));
    }

    @Test
    void integratedEnvelopeOmitsOnlyTheEmptySourceAndKeepsTheNestedPayload() throws IOException {
        var entry = templates.get("TARGET_PARAM_RULE.ENVELOPE_FORWARD.INTEGRATED");
        assertThat(entry.dictCode()).isEqualTo("target_request_schema_financial");
        assertEnvelope(entry, List.of("sign"), Map.of(
                "cstNo", "customer", "version", "1.0", "platNo", "platform", "signType", "example",
                "body", Map.of("param", MAPPED)));
    }

    private void assertEnvelope(SchemaRuleBuiltinCatalog.Entry entry, List<String> omitted,
                                Map<String, Object> expectedBody) throws IOException {
        var original = legacy.required(entry.dictCode());
        var expected = JSON.treeToValue(original, RequestSchemaDefinition.class);
        expected.getProperties().keySet().removeAll(omitted);
        var actual = JSON.readValue(entry.definition(), RequestSchemaDefinition.class);
        assertThat(actual).usingRecursiveComparison().ignoringFieldsMatchingRegexes(".*description").isEqualTo(expected);

        var variables = mock(EnvironmentVariableRepository.class);
        when(variables.listByAppId("target-app")).thenReturn(List.of(
                variable("cstNo", "customer"), variable("version", "1.0"),
                variable("platNo", "platform"), variable("signType", "example")));
        var resolver = new GeneralDataSchemaDefinitionResolver();
        ReflectionTestUtils.setField(resolver, "environmentVariableRepository", variables);
        resolver.init();
        var inbound = new RequestDataParam().setAppId("source-app").setCode("customer.create").setParam("original");
        var request = new TaskRpcRequest();
        request.setBody(RequestBodyDataResolver.of(Map.of("id", "mapped"), SchemaFieldTypeEnum.JSON));
        var invocation = new TaskRpcInvocation().setTransformTask(new TransformTask().setTargetAppId("target-app"))
                .setRpcRequest(request);

        // 运行时对照必须继续读完整旧信封，否则会掩盖删除字段造成的行为变化。
        var before = resolver.resolveTargetRequestData(original.toString(), inbound, invocation);
        assertThat(before).isEqualTo(expectedBody);
        assertThat(resolver.resolveTargetRequestData(entry.definition(), inbound, invocation)).isEqualTo(before);
    }

    private EnvironmentVariable variable(String name, String value) {
        return new EnvironmentVariable().setVariableKey(name).setVariableValue(value);
    }
}
