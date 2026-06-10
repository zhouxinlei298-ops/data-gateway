package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MappingTargetReaderTest {

    private final MappingTargetReader reader = new MappingTargetReader();

    @Test
    void readScalarAndOneLevelArrayValuesFromMappedObject() {
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(),
                SchemaFieldTypeEnum.JSON,
                Map.of(
                        "userCode", "U-001",
                        "organizationList", List.of(Map.of("objectId", "ORG-1"))),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readTargetValue(context, "userCode")).isEqualTo("U-001");
        assertThat(reader.readTargetValue(context, "organizationList.objectId"))
                .isEqualTo(List.of("ORG-1"));
    }

    @Test
    void readScalarValuesFromMappedArrayBody() {
        MappingExecutionContext context = MappingExecutionContext.from(
                List.of(Map.of("userCode", "U-001"), Map.of("userCode", "U-002")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                List.of(Map.of("userCode", "U-001"), Map.of("userCode", "U-002")),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readTargetValue(context, "userCode"))
                .isEqualTo(List.of("U-001", "U-002"));
    }
}
