package org.apollo.data.gateway.infrastructure.framework.resolver;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RequestBodyDataResolverTest {

    @Test
    void resolveBodyUsesSingleDecisionEntryForSchemaAndRuntimeType() {
        RequestBodyData bodyData = RequestBodyDataResolver.of("{\"id\":\"u-1\"}", SchemaFieldTypeEnum.STRING);

        RequestBodyDataResolver.BodyResolution resolution = RequestBodyDataResolver.resolveBody(bodyData);

        assertThat(resolution.declaredType()).isEqualTo(SchemaFieldTypeEnum.STRING);
        assertThat(resolution.inferredType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(resolution.effectiveType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(resolution.isObject()).isTrue();
    }

    @Test
    void resolveBodyKeepsExplicitScalarSchemaType() {
        RequestBodyData bodyData = RequestBodyDataResolver.of("123", SchemaFieldTypeEnum.NUMBER);

        RequestBodyDataResolver.BodyResolution resolution = RequestBodyDataResolver.resolveBody(bodyData);

        assertThat(resolution.declaredType()).isEqualTo(SchemaFieldTypeEnum.NUMBER);
        assertThat(resolution.effectiveType()).isEqualTo(SchemaFieldTypeEnum.NUMBER);
        assertThat(resolution.isScalar()).isTrue();
    }

    @Test
    void convertStructuredJsonObjectBodyToMap() {
        Map<String, Object> body = Map.of("id", "u-1", "enabled", true);
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(body);

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1")
                .containsEntry("enabled", true);
    }

    @Test
    void convertJsonObjectStringBodyWithStringBodyTypeToMap() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
        bodyData.setBody("""
                {
                  "dataInfo": {
                    "id": "u-1"
                  }
                }
                """);

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsKey("dataInfo");
    }

    @Test
    void convertJsonArrayStringBodyWithStringBodyTypeToFirstMap() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.STRING);
        bodyData.setBody("""
                [
                  {"id": "u-1"},
                  {"id": "u-2"}
                ]
                """);

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1");
    }

    @Test
    void convertBodyToStringAllowsMissingBodyType() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBody(Map.of("id", "u-1"));

        String result = RequestBodyDataResolver.convertBodyToString(bodyData);

        assertThat(result).contains("\"id\":\"u-1\"");
    }

    @Test
    void convertBodyToStringUsesSchemaTypeBeforeRuntimeString() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody("plain-text");

        String result = RequestBodyDataResolver.convertBodyToString(bodyData);

        assertThat(result).isEqualTo("\"plain-text\"");
    }

    @Test
    void convertBodyToStringKeepsScalarSchemaTypesAsPlainText() {
        assertThat(RequestBodyDataResolver.convertBodyToString(RequestBodyDataResolver.of("123", SchemaFieldTypeEnum.NUMBER)))
                .isEqualTo("123");
        assertThat(RequestBodyDataResolver.convertBodyToString(RequestBodyDataResolver.of("12.34", SchemaFieldTypeEnum.DECIMAL)))
                .isEqualTo("12.34");
        assertThat(RequestBodyDataResolver.convertBodyToString(RequestBodyDataResolver.of("false", SchemaFieldTypeEnum.BOOLEAN)))
                .isEqualTo("false");
    }

    @Test
    void convertStringBodyToMapReturnsEmptyMapWhenSchemaTypeIsScalar() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.NUMBER);
        bodyData.setBody("123");

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).isEmpty();
    }

    @Test
    void inferBodyTypeFromRuntimeShape() {
        assertThat(RequestBodyDataResolver.inferBodyType(Map.of("id", "u-1"), SchemaFieldTypeEnum.STRING))
                .isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(RequestBodyDataResolver.inferBodyType(List.of(Map.of("id", "u-1")), SchemaFieldTypeEnum.STRING))
                .isEqualTo(SchemaFieldTypeEnum.JSON_ARRAY);
        assertThat(RequestBodyDataResolver.inferBodyType("{\"id\":\"u-1\"}", SchemaFieldTypeEnum.STRING))
                .isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(RequestBodyDataResolver.inferBodyType("plain-text", SchemaFieldTypeEnum.JSON))
                .isEqualTo(SchemaFieldTypeEnum.STRING);
    }

    @Test
    void normalizeBodyParsesJsonStringToRuntimeShape() {
        RequestBodyData objectBody = RequestBodyDataResolver.normalizeBody("{\"id\":\"u-1\"}", SchemaFieldTypeEnum.STRING);
        RequestBodyData arrayBody = RequestBodyDataResolver.normalizeBody("[{\"id\":\"u-1\"}]", SchemaFieldTypeEnum.STRING);
        RequestBodyData textBody = RequestBodyDataResolver.normalizeBody("plain-text", SchemaFieldTypeEnum.JSON);

        assertThat(objectBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON);
        assertThat(objectBody.getBody()).isInstanceOf(Map.class);
        assertThat(arrayBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.JSON_ARRAY);
        assertThat(arrayBody.getBody()).isInstanceOf(List.class);
        assertThat(textBody.getBodyType()).isEqualTo(SchemaFieldTypeEnum.STRING);
        assertThat(textBody.getBody()).isEqualTo("plain-text");
    }

    @Test
    void convertStructuredJsonArrayBodyToFirstMap() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON_ARRAY);
        bodyData.setBody(List.of(
                Map.of("id", "u-1"),
                Map.of("id", "u-2")));

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1");
    }

    @Test
    void convertBodyToMapListReturnsFullStructuredArray() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON_ARRAY);
        bodyData.setBody("""
                [
                  {"id": "u-1"},
                  {"id": "u-2"}
                ]
                """);

        List<Map<String, Object>> result = RequestBodyDataResolver.convertBodyToMapList(bodyData);

        assertThat(result).hasSize(2);
        assertThat(result.get(0)).containsEntry("id", "u-1");
        assertThat(result.get(1)).containsEntry("id", "u-2");
    }

    @Test
    void convertJsonNodeObjectBodyToMap() throws Exception {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(DataMappingRequestResolver.OBJECT_MAPPER.readTree("""
                {
                  "id": "u-1",
                  "enabled": true
                }
                """));

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1")
                .containsEntry("enabled", true);
    }

    @Test
    void convertPojoJsonArrayBodyToFirstMap() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON_ARRAY);
        bodyData.setBody(List.of(
                new Body("u-1", true),
                new Body("u-2", false)));

        Map<String, Object> result = RequestBodyDataResolver.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1")
                .containsEntry("enabled", true);
    }

    private record Body(String id, boolean enabled) {
    }
}
