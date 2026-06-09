package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingPlanExecutorTest {

    private final MappingPlanExecutor executor = new MappingPlanExecutor();

    @Test
    void executePreservesFlatFieldMappingShape() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "objectId", FieldTypeEnum.NUMBER),
                        step("/projectCode", "projectCode", FieldTypeEnum.STRING),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/subjectType")
                                .targetCode("subjectType")
                                .targetTypeCode(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .valueMapping(Map.of("1", "ENTERPRISE"))
                                .build(),
                        step("/finishDateTime", "finishDateTime", FieldTypeEnum.LOCAL_DATE_TIME)))
                .build();

        Object result = executor.execute(
                Map.of(
                        "id", 1001,
                        "projectCode", "P-001",
                        "subjectType", "1",
                        "finishDateTime", "2026-06-09 10:30:00"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "objectId", 1001,
                "projectCode", "P-001",
                "subjectType", "ENTERPRISE",
                "finishDateTime", "2026-06-09 10:30:00"));
    }

    @Test
    void executePreservesOneLevelFilesCollectionMappingShape() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        step("/socialCreditCode", "socialCreditCode", FieldTypeEnum.STRING),
                        step("/files", "files", FieldTypeEnum.ARRAY),
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                        step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING),
                        step("/files/fileUrl", "files.fileUrl", FieldTypeEnum.ARRAY_STRING)))
                .build();

        Object result = executor.execute(
                Map.of(
                        "id", 1001,
                        "socialCreditCode", "91330000MA",
                        "files", List.of(Map.of(
                                "fileId", "f-1",
                                "fileName", "license.pdf",
                                "fileUrl", "https://example.com/license.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "id", 1001,
                "socialCreditCode", "91330000MA",
                "files", List.of(Map.of(
                        "fileId", "f-1",
                        "fileName", "license.pdf",
                        "fileUrl", "https://example.com/license.pdf"))));
    }

    @Test
    void executeRejectsUnsupportedBodyTypeLikeExistingTransformRequestBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(step("/id", "id", FieldTypeEnum.STRING)))
                .build();

        assertThatThrownBy(() -> executor.execute("plain-text", SchemaFieldTypeEnum.STRING, plan))
                .hasMessageContaining("暂时不支持的请求体类型");
    }

    private static MappingFieldStep step(String sourcePath, String targetCode, FieldTypeEnum type) {
        return MappingFieldStep.builder()
                .sourceFieldPath(sourcePath)
                .targetCode(targetCode)
                .targetTypeCode(type.getCode())
                .required(false)
                .build();
    }
}
