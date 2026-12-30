package org.apollo.data.gateway.infrastructure.framework.resolver.skeleton;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaRuleKindEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 结构规则必须能被运行时识别，目标入参的业务数据只能出现一次。
 *
 * @author zhouxinlei
 * @since 2026-12-30
 */
class SchemaRuleValidatorTest {

    private final SchemaRuleValidator validator = new SchemaRuleValidator();

    @Test
    void offersOnlyInboundRequestParameters() {
        assertEquals(List.of("appId", "code", "param"), SchemaRuleValidator.requestParamNames());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "null", "[]", "42", "{",
            "{\"type\":\"JSON\",\"x-role\":\"request_data\"} {}",
            "{\"type\":\"STRING\",\"type\":\"JSON\",\"x-role\":\"request_data\"}"})
    void rejectsAnythingOtherThanOneUnambiguousJsonObject(String definition) {
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.REQUEST_DATA, definition));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"x-role\":\"request_data\"}",
            "{\"type\":\"json\",\"x-role\":\"request_data\"}",
            "{\"type\":\"UNKNOWN\",\"x-role\":\"request_data\"}",
            "{\"type\":1,\"x-role\":\"request_data\"}",
            "{\"type\":\"JSON\",\"x-role\":\"request_data\",\"properties\":[]}",
            "{\"type\":\"OBJECT\",\"properties\":{\"data\":{\"type\":\"JSON\",\"x-role\":\"request_data\"},\"other\":null}}",
            "{\"type\":\"OBJECT\",\"properties\":{\"data\":{\"type\":\"JSON\",\"x-role\":\"request_data\"},\"other\":{\"type\":\"STRING\",\"x-role\":\"response_data\"}}}",
            "{\"type\":\"OBJECT\",\"properties\":{\"data\":{\"type\":\"JSON\",\"x-role\":\"request_data\"},\"other\":{\"type\":\"STRING\",\"datasource\":\"missing\"}}}",
            "{\"type\":\"OBJECT\",\"properties\":{\"data\":{\"type\":\"JSON\",\"x-role\":\"request_data\"},\"outer\":{\"type\":\"OBJECT\",\"properties\":{\"nested\":{\"type\":\"string\"}}}}}"
    })
    void checksTypesRolesAndSourcesEvenOutsideTheSelectedDataField(String definition) {
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.REQUEST_DATA, definition));
    }

    @ParameterizedTest
    @CsvSource({"REQUEST_DATA, request_data", "RESPONSE_DATA, response_data"})
    void requiresExactlyOneDataRoleAtRootOrOnAnImmediateProperty(SchemaRuleKindEnum kind, String role) {
        String data = """
                {"type":"JSON_ARRAY","x-role":"%s"}
                """.formatted(role);
        String wrapped = """
                {"type":"OBJECT","properties":{"data":%s}}
                """.formatted(data);
        validator.validate(kind, data);
        validator.validate(kind, wrapped);

        assertThrows(ArgumentException.class, () -> validator.validate(kind, """
                {"type":"OBJECT","properties":{}}
                """));
        assertThrows(ArgumentException.class, () -> validator.validate(kind, """
                {"type":"OBJECT","x-role":"%s","properties":{"data":%s}}
                """.formatted(role, data)));
        assertThrows(ArgumentException.class, () -> validator.validate(kind, """
                {"type":"OBJECT","properties":{"one":%s,"two":%s}}
                """.formatted(data, data)));
        assertThrows(ArgumentException.class, () -> validator.validate(kind, """
                {"type":"OBJECT","properties":{"nested":%s}}
                """.formatted(wrapped)));
    }

    @Test
    void acceptsEitherAnImmediateStatusCodeOrAnErrorCodeWithAMatchValue() {
        validator.validate(SchemaRuleKindEnum.RESPONSE_RESULT, """
                {"type":"OBJECT","properties":{"code":{"type":"NUMBER","x-role":"status_code"},
                    "result":{"type":"OBJECT","x-role":"result_data"}}}
                """);
        validator.validate(SchemaRuleKindEnum.RESPONSE_RESULT, """
                {"type":"OBJECT","properties":{"respCode":{"type":"STRING","x-role":"error_code","matchValue":"00000000"}}}
                """);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"type":"NUMBER","x-role":"status_code"}
            """,
            """
            {"type":"OBJECT","properties":{"nested":{"type":"OBJECT","x-role":"result_data",
                "properties":{"code":{"type":"NUMBER","x-role":"status_code"}}}}}
            """,
            """
            {"type":"OBJECT","properties":{"code":{"type":"STRING","x-role":"error_code"}}}
            """,
            """
            {"type":"OBJECT","properties":{"code":{"type":"STRING","x-role":"error_code","matchValue":"  "}}}
            """,
            """
            {"type":"OBJECT","properties":{"msg":{"type":"STRING","x-role":"error_message","matchValue":"ok"}}}
            """,
            """
            {"type":"OBJECT","properties":{"code":{"type":"NUMBER","x-role":"status_code"},"extra":{"type":"STRING"}}}
            """
    })
    void rejectsUndecidableResponsesAndFieldsWithoutAProcessor(String definition) {
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.RESPONSE_RESULT, definition));
    }

    @Test
    void countsMappedDataOnlyOnLeavesAcrossTheWholeEnvelope() {
        validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"OBJECT","properties":{
                    "head":{"type":"OBJECT","required":true,"properties":{
                        "code":{"type":"STRING","required":true,"datasource":"request_param"},
                        "region":{"type":"STRING","required":true,"datasource":"environment_variable"}}},
                    "body":{"type":"OBJECT","properties":{
                        "payload":{"type":"JSON","required":true,"datasource":"transform_task"}}}}}
                """);
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"OBJECT","properties":{"code":{"type":"STRING","datasource":"request_param"}}}
                """));
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"OBJECT","properties":{
                    "body":{"type":"STRING","datasource":"transform_task"},
                    "more":{"type":"OBJECT","properties":{
                        "copy":{"type":"JSON","datasource":"transform_task"}}}}}
                """));
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"OBJECT","properties":{"body":{"type":"OBJECT","datasource":"transform_task"}}}
                """));
    }

    @Test
    void limitsTargetNestingToObjectsAndDoesNotTreatTheRootAsALeaf() {
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"STRING","datasource":"transform_task"}
                """));
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"JSON","properties":{"body":{"type":"STRING","datasource":"transform_task"}}}
                """));
        assertThrows(ArgumentException.class, () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, """
                {"type":"OBJECT","properties":{
                    "body":{"type":"STRING","datasource":"transform_task"},
                    "head":{"type":"ARRAY","properties":{"code":{"type":"STRING","datasource":"request_param"}}}}}
                """));
    }

    @Test
    void requiresASourceForEachRequiredLeafEvenInNestedObjects() {
        String definition = """
                {"type":"OBJECT","properties":{
                    "body":{"type":"STRING","datasource":"transform_task"},
                    "head":{"type":"OBJECT","required":true,"properties":{
                        "region":{"type":"STRING","required":%s}}}}}
                """;
        validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, definition.formatted(false));
        assertThrows(ArgumentException.class,
                () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, definition.formatted(true)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sign", "timestamp", "nonce", "AppId", "unknown"})
    void rejectsUnknownInboundParametersEvenWhenOptionalAndNested(String fieldName) {
        String definition = """
                {"type":"OBJECT","properties":{
                    "body":{"type":"STRING","datasource":"transform_task"},
                    "head":{"type":"OBJECT","properties":{
                        "%s":{"type":"STRING","required":false,"datasource":"request_param"}}}}}
                """;
        assertThrows(ArgumentException.class,
                () -> validator.validate(SchemaRuleKindEnum.TARGET_PARAM_RULE, definition.formatted(fieldName)));
    }
}
