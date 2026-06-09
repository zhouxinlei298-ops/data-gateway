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

    @Test
    void executeWithTraceRecordsMappedTargetValues() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "objectId", FieldTypeEnum.NUMBER),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/subjectType")
                                .targetCode("subjectType")
                                .targetTypeCode(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .valueMapping(Map.of("1", "ENTERPRISE"))
                                .build()))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("id", 1001, "subjectType", "1"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of(
                "objectId", 1001,
                "subjectType", "ENTERPRISE"));
        assertThat(result.traces())
                .extracting(MappingTrace::getSourceFieldPath, MappingTrace::getTargetCode, MappingTrace::getFinalValue, MappingTrace::isMapped)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("/id", "objectId", 1001, true),
                        org.assertj.core.groups.Tuple.tuple("/subjectType", "subjectType", "ENTERPRISE", true));
    }

    @Test
    void executeWithTraceExplainsSourceDefaultValueMappingAndArrayValues() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        MappingFieldStep.builder()
                                .sourceFieldPath("/subjectType")
                                .targetCode("subjectType")
                                .targetTypeCode(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .valueMapping(Map.of("1", "ENTERPRISE"))
                                .build(),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/sourceSystem")
                                .targetCode("sourceSystem")
                                .targetTypeCode(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .defaultValue("UNKNOWN")
                                .build(),
                        step("/files", "files", FieldTypeEnum.ARRAY),
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING)))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of(
                        "subjectType", "1",
                        "files", List.of(Map.of("fileId", "f-1"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of(
                "subjectType", "ENTERPRISE",
                "sourceSystem", "UNKNOWN",
                "files", List.of(Map.of("fileId", "f-1"))));
        assertThat(result.traces())
                .extracting(MappingTrace::getSourceValue,
                        MappingTrace::isDefaultApplied,
                        MappingTrace::isValueMappingApplied,
                        MappingTrace::getSkipReason,
                        MappingTrace::getErrorMessage)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("1", false, true, null, null),
                        org.assertj.core.groups.Tuple.tuple(null, true, false, null, null),
                        org.assertj.core.groups.Tuple.tuple(List.of(Map.of("fileId", "f-1")), false, false, null, null),
                        org.assertj.core.groups.Tuple.tuple(List.of("f-1"), false, false, null, null));
    }

    @Test
    void executeWithTraceCollectsValuesForJsonArrayBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/status")
                                .targetCode("status")
                                .targetTypeCode(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .valueMapping(Map.of("1", "DONE"))
                                .build()))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                List.of(
                        Map.of("id", 1001, "status", "1"),
                        Map.of("id", 1002, "status", "2")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                plan);

        assertThat(result.body()).isEqualTo(List.of(
                Map.of("id", 1001, "status", "DONE"),
                Map.of("id", 1002, "status", "2")));
        assertThat(result.traces())
                .extracting(MappingTrace::getSourceValue,
                        MappingTrace::getFinalValue,
                        MappingTrace::isValueMappingApplied,
                        MappingTrace::isMapped)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(List.of(1001, 1002), List.of(1001, 1002), false, true),
                        org.assertj.core.groups.Tuple.tuple(List.of("1", "2"), List.of("DONE", "2"), true, true));
    }

    @Test
    void executeWithTraceMarksMissingOptionalFieldAsSkipped() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(step("/missingCode", "missingCode", FieldTypeEnum.STRING)))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("id", 1001),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of());
        assertThat(result.traces())
                .extracting(MappingTrace::getSourceValue,
                        MappingTrace::getFinalValue,
                        MappingTrace::isMapped,
                        MappingTrace::isDefaultApplied,
                        MappingTrace::isValueMappingApplied,
                        MappingTrace::getSkipReason,
                        MappingTrace::getErrorMessage)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        null, null, false, false, false, "SOURCE_VALUE_EMPTY", null));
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
