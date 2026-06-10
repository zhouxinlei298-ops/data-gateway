package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MappingValueReaderTest {

    private final MappingValueReader reader = new MappingValueReader();

    @Test
    void readScalarAndOneLevelArrayValuesFromJsonObjectContext() {
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(
                        "userCode", "U-001",
                        "organizationList", List.of(Map.of("objectId", "ORG-1"))),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readSourceValue(context, "/userCode")).isEqualTo("U-001");
        assertThat(reader.readSourceValue(context, "/organizationList"))
                .isEqualTo(List.of(Map.of("objectId", "ORG-1")));
        assertThat(reader.readSourceValue(context, "/organizationList/objectId"))
                .isEqualTo(List.of("ORG-1"));
    }

    @Test
    void readValuesFromJsonStringContext() {
        MappingExecutionContext context = MappingExecutionContext.from(
                """
                        {
                          "userCode": "U-001",
                          "organizationList": [
                            {
                              "objectId": "ORG-1"
                            }
                          ]
                        }
                        """,
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readSourceValue(context, "/userCode")).isEqualTo("U-001");
        assertThat(reader.readSourceValue(context, "/organizationList/objectId"))
                .isEqualTo(List.of("ORG-1"));
    }

    @Test
    void readScalarValuesFromJsonArrayContext() {
        MappingExecutionContext context = MappingExecutionContext.from(
                List.of(
                        Map.of("userCode", "U-001"),
                        Map.of("userCode", "U-002")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                List.of(Map.of("userCode", "U-001"), Map.of("userCode", "U-002")),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readSourceValue(context, "/userCode"))
                .isEqualTo(List.of("U-001", "U-002"));
    }

    @Test
    void detectMissingOrEmptySourceValues() {
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of("userCode", ""),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.isMissingOrEmptySource(context, "/userCode")).isTrue();
        assertThat(reader.isMissingOrEmptySource(context, "/missingCode")).isTrue();
    }
}
