package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.databind.JsonNode;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DataMappingRequestResolverStructuredInputTest {

    @Test
    void parseMapProducesSameResultAsJsonString() {
        Map<String, Object> body = Map.of(
                "id", "u-1",
                "name", "Alice",
                "status", true,
                "organizations", List.of(Map.of("id", "org-1", "name", "Apollo")));
        String json = toJson(body);
        List<DataFieldMapping> fields = fields();

        Map<String, Object> fromString = DataMappingRequestResolver.parseJsonToMap(json, fields);
        Map<String, Object> fromMap = DataMappingRequestResolver.parseJsonToMap(body, fields);

        assertThat(fromMap).isEqualTo(fromString);
    }

    @Test
    void parseJsonNodeProducesSameResultAsJsonString() throws Exception {
        String json = """
                {
                  "id": "u-1",
                  "name": "Alice",
                  "status": true,
                  "organizations": [
                    {
                      "id": "org-1",
                      "name": "Apollo"
                    }
                  ]
                }
                """;
        JsonNode node = DataMappingRequestResolver.OBJECT_MAPPER.readTree(json);
        List<DataFieldMapping> fields = fields();

        Map<String, Object> fromString = DataMappingRequestResolver.parseJsonToMap(json, fields);
        Map<String, Object> fromNode = DataMappingRequestResolver.parseJsonToMap(node, fields);

        assertThat(fromNode).isEqualTo(fromString);
    }

    @Test
    void parseListProducesSameResultAsJsonArrayString() {
        List<Map<String, Object>> body = List.of(
                Map.of(
                        "id", "u-1",
                        "name", "Alice",
                        "status", true,
                        "organizations", List.of(Map.of("id", "org-1", "name", "Apollo"))),
                Map.of(
                        "id", "u-2",
                        "name", "Bob",
                        "status", false,
                        "organizations", List.of(Map.of("id", "org-2", "name", "Gateway"))));
        String json = toJson(body);
        List<DataFieldMapping> fields = fields();

        List<Map<String, Object>> fromString = DataMappingRequestResolver.parseJsonToList(json, fields);
        List<Map<String, Object>> fromList = DataMappingRequestResolver.parseJsonToList(body, fields);

        assertThat(fromList).isEqualTo(fromString);
    }

    private static String toJson(Object body) {
        try {
            return DataMappingRequestResolver.OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<DataFieldMapping> fields() {
        return List.of(
                field("userId", "/id", "STRING"),
                field("userName", "/name", "STRING"),
                field("enabled", "/status", "BOOLEAN"),
                field("organizations", "/organizations", "ARRAY"),
                field("organizations.id", "/organizations/id", "ARRAY_STRING"),
                field("organizations.name", "/organizations/name", "ARRAY_STRING"));
    }

    private static DataFieldMapping field(String code, String path, String type) {
        return DataFieldMapping.builder()
                .paramCode(code)
                .paramPath(path)
                .paramType(type)
                .required(false)
                .build();
    }
}
