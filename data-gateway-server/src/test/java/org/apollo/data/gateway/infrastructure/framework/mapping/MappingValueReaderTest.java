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
    void readNestedObjectPropertyValues() {
        MappingExecutionContext context = MappingExecutionContext.from(
                """
                        {
                          "username": "csgys002",
                          "enterpriseInfo": {
                            "socialCreditCode": "914101047295990467",
                            "enterpriseName": "徐健楠",
                            "contact": {
                              "phone": "13968075858"
                            }
                          }
                        }
                        """,
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.readSourceValue(context, "/enterpriseInfo/socialCreditCode"))
                .isEqualTo("914101047295990467");
        assertThat(reader.readSourceValue(context, "/enterpriseInfo/enterpriseName"))
                .isEqualTo("徐健楠");
        // 深层嵌套对象属性
        assertThat(reader.readSourceValue(context, "/enterpriseInfo/contact/phone"))
                .isEqualTo("13968075858");
        // 嵌套对象缺失返回 null
        assertThat(reader.readSourceValue(context, "/enterpriseInfo/missing")).isNull();
        assertThat(reader.readSourceValue(context, "/notExist/socialCreditCode")).isNull();
    }

    @Test
    void detectMissingOrEmptyNestedObjectPropertyValues() {
        MappingExecutionContext context = MappingExecutionContext.from(
                Map.of(
                        "enterpriseInfo", Map.of("socialCreditCode", "914101047295990467", "enterpriseName", "")),
                SchemaFieldTypeEnum.JSON,
                Map.of(),
                CompiledMappingPlan.builder().mappingId(10L).steps(List.of()).build());

        assertThat(reader.isMissingOrEmptySource(context, "/enterpriseInfo/socialCreditCode")).isFalse();
        assertThat(reader.isMissingOrEmptySource(context, "/enterpriseInfo/enterpriseName")).isTrue();
        assertThat(reader.isMissingOrEmptySource(context, "/enterpriseInfo/missing")).isTrue();
        assertThat(reader.isMissingOrEmptySource(context, "/notExist/socialCreditCode")).isTrue();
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
