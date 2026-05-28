package org.apollo.data.gateway.infrastructure.framework.utils;

import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RequestBodyDataUtilsTest {

    @Test
    void convertStructuredJsonObjectBodyToMap() {
        Map<String, Object> body = Map.of("id", "u-1", "enabled", true);
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
        bodyData.setBody(body);

        Map<String, Object> result = RequestBodyDataUtils.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1")
                .containsEntry("enabled", true);
    }

    @Test
    void convertStructuredJsonArrayBodyToFirstMap() {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBodyType(SchemaFieldTypeEnum.JSON_ARRAY);
        bodyData.setBody(List.of(
                Map.of("id", "u-1"),
                Map.of("id", "u-2")));

        Map<String, Object> result = RequestBodyDataUtils.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1");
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

        Map<String, Object> result = RequestBodyDataUtils.convertBodyToMap(bodyData);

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

        Map<String, Object> result = RequestBodyDataUtils.convertBodyToMap(bodyData);

        assertThat(result).containsEntry("id", "u-1")
                .containsEntry("enabled", true);
    }

    private record Body(String id, boolean enabled) {
    }
}
