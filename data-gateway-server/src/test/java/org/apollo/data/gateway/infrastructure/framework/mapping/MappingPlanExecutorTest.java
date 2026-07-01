package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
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
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/id", "objectId", FieldTypeEnum.NUMBER),
                        step("/projectCode", "projectCode", FieldTypeEnum.STRING),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/subjectType")
                                .targetFieldCode("subjectType")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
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
                .pluginMappingEnabled(true)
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
    void executeRebuildsOneLevelObjectMappingShape() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        step("/user", "user", FieldTypeEnum.OBJECT),
                        step("/user/name", "user.name", FieldTypeEnum.STRING),
                        step("/user/age", "user.age", FieldTypeEnum.NUMBER)))
                .build();

        Object result = executor.execute(
                Map.of(
                        "id", 1001,
                        "user", Map.of("name", "Ada", "age", 28)),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "id", 1001,
                "user", Map.of("name", "Ada", "age", 28)));
    }

    @Test
    void executeParsesObjectStaticDefaultValue() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/user")
                        .targetFieldCode("user")
                        .targetFieldType(FieldTypeEnum.OBJECT.getCode())
                        .required(false)
                        .defaultValueRule(DefaultValueRule.staticValue("{\"name\":\"Ada\"}"))
                        .build()))
                .build();

        Object result = executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan);

        assertThat(result).isEqualTo(Map.of("user", Map.of("name", "Ada")));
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
                                .targetFieldCode("subjectType")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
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
        assertThat(result.traces().get(1).getPluginNames())
                .containsExactly("ValueMappingModePlugin");
    }

    @Test
    void executeWithTraceExplainsSourceDefaultValueMappingAndArrayValues() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        MappingFieldStep.builder()
                                .sourceFieldPath("/subjectType")
                                .targetFieldCode("subjectType")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                                .valueMapping(Map.of("1", "ENTERPRISE"))
                                .build(),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/sourceSystem")
                                .targetFieldCode("sourceSystem")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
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
                                .targetFieldCode("status")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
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
                Map.of("id", 1002)));
        assertThat(result.traces())
                .extracting(MappingTrace::getSourceValue,
                        MappingTrace::getFinalValue,
                        MappingTrace::isValueMappingApplied,
                        MappingTrace::isMapped)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(List.of(1001, 1002), List.of(1001, 1002), false, true),
                        org.assertj.core.groups.Tuple.tuple(List.of("1", "2"), Arrays.asList("DONE", null), true, true));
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

    @Test
    void executeWithTraceRecordsConditionSkipFromPluginBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/paymentTime")
                        .targetFieldCode("paymentTime")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .mappingMode(MappingModeEnum.ADVANCED.getCode())
                        .conditionRule(MappingConditionRule.builder()
                                .leftPath("/status")
                                .operator(MappingConditionOperator.EQ)
                                .rightValue("PAID")
                                .build())
                        .build()))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("status", "PENDING", "paymentTime", "2026-06-10 08:30:00"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of());
        assertThat(result.traces())
                .extracting(MappingTrace::isConditionMatched,
                        MappingTrace::isMapped,
                        MappingTrace::getSkipReason,
                        MappingTrace::getFinalValue)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        false, false, "CONDITION_NOT_MATCHED", null));
    }

    @Test
    void executeWithTraceRecordsComposePluginResultInBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/firstName")
                        .targetFieldCode("fullName")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .mappingMode(MappingModeEnum.ADVANCED.getCode())
                        .composeRule(ComposeRule.builder()
                                .type(ComposeRuleType.TEMPLATE)
                                .sourceFieldPaths(List.of("/firstName", "/lastName"))
                                .template("${firstName} ${lastName}")
                                .build())
                        .build()))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("firstName", "Ada", "lastName", "Lovelace"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of("fullName", "Ada Lovelace"));
        assertThat(result.traces())
                .extracting(MappingTrace::isComposeApplied,
                        MappingTrace::getSourceValue,
                        MappingTrace::getFinalValue,
                        MappingTrace::isMapped)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        true, "Ada", "Ada Lovelace", true));
    }

    @Test
    void executeWithTraceRecordsTypeConversionPluginResultInBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/businessDate")
                        .targetFieldCode("businessDate")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .typeConversionRule(TypeConversionRule.builder()
                                .type(TypeConversionType.DATE_FORMAT)
                                .sourcePattern("yyyyMMdd")
                                .targetPattern("yyyy-MM-dd")
                                .build())
                        .build()))
                .build();

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("businessDate", "20260610"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of("businessDate", "2026-06-10"));
        assertThat(result.traces())
                .extracting(MappingTrace::isTypeConversionApplied,
                        MappingTrace::getSourceValue,
                        MappingTrace::getFinalValue,
                        MappingTrace::isMapped)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        true, "20260610", "2026-06-10", true));
        assertThat(result.traces().get(0).getPluginNames())
                .containsExactly("SourceValueMappingModePlugin", "DateFormatTypeConversionPlugin");
    }

    @Test
    void executeAppliesPluginRulesInBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        MappingFieldStep.builder()
                                .sourceFieldPath("/firstName")
                                .targetFieldCode("fullName")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.ADVANCED.getCode())
                                .composeRule(ComposeRule.builder()
                                        .type(ComposeRuleType.TEMPLATE)
                                        .sourceFieldPaths(List.of("/firstName", "/lastName"))
                                        .template("${firstName} ${lastName}")
                                        .build())
                                .build(),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/businessDate")
                                .targetFieldCode("businessDate")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .typeConversionRule(TypeConversionRule.builder()
                                        .type(TypeConversionType.DATE_FORMAT)
                                        .sourcePattern("yyyyMMdd")
                                        .targetPattern("yyyy-MM-dd")
                                        .build())
                                .build(),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/sourceSystem")
                                .targetFieldCode("sourceSystem")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                                .build()))
                .build();

        Object result = executor.execute(
                Map.of("firstName", "Ada", "lastName", "Lovelace", "businessDate", "20260610"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "fullName", "Ada Lovelace",
                "businessDate", "2026-06-10",
                "sourceSystem", "UNKNOWN"));
    }

    @Test
    void executePluginMappingAppliesMappingModeSemanticsFromCompiledFieldMappings() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        CompiledMappingPlan plan = compiler.compile(10L, List.of(
                fieldMapping("/userCode", "userCode", FieldTypeEnum.STRING)
                        .setMappingMode(MappingModeEnum.SOURCE_VALUE.getCode()),
                fieldMapping("/sourceSystem", "sourceSystem", FieldTypeEnum.STRING)
                        .setMappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                        .setStaticValue("ERP"),
                fieldMapping("/status", "status", FieldTypeEnum.STRING)
                        .setMappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                        .setValueMapping(Map.of("1", "PAID")),
                fieldMapping("/unknownStatus", "unknownStatus", FieldTypeEnum.STRING)
                        .setMappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                        .setValueMapping(Map.of("1", "PAID")),
                fieldMapping("/firstName", "fullName", FieldTypeEnum.STRING)
                        .setMappingMode(MappingModeEnum.ADVANCED.getCode())
                        .setTransformExpr("""
                                {
                                  "composeRule": {
                                    "type": "TEMPLATE",
                                    "sourceFieldPaths": ["/firstName", "/lastName"],
                                    "template": "${firstName} ${lastName}"
                                  }
                                }
                                """)));

        Object result = executor.execute(
                Map.of(
                        "userCode", "u-1",
                        "sourceSystem", "CRM",
                        "status", "1",
                        "unknownStatus", "9",
                        "firstName", "Ada",
                        "lastName", "Lovelace"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        assertThat(result).isEqualTo(Map.of(
                "userCode", "u-1",
                "sourceSystem", "ERP",
                "status", "PAID",
                "fullName", "Ada Lovelace"));
    }

    @Test
    void executeStaticValueMappingModeAlwaysUsesConfiguredValue() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/sourceSystem")
                        .targetFieldCode("sourceSystem")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .mappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                        .staticValue("ERP")
                        .required(false)
                        .build()))
                .build();

        Object result = executor.execute(
                Map.of("sourceSystem", "CRM"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of("sourceSystem", "ERP"));
    }

    @Test
    void executeStaticValueMappingModeCanSatisfyRequiredFieldWithoutSourcePath() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/sourceSystem")
                        .targetFieldCode("sourceSystem")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .mappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                        .staticValue("ERP")
                        .required(true)
                        .build()))
                .build();

        Object result = executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan);

        assertThat(result).isEqualTo(Map.of("sourceSystem", "ERP"));
    }

    @Test
    void executeComposeRuleCanSatisfyRequiredFieldBeforeFinalValidation() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/missing")
                        .targetFieldCode("fullName")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(true)
                        .mappingMode(MappingModeEnum.ADVANCED.getCode())
                        .composeRule(ComposeRule.builder()
                                .type(ComposeRuleType.TEMPLATE)
                                .sourceFieldPaths(List.of("/firstName", "/lastName"))
                                .template("${firstName} ${lastName}")
                                .build())
                        .build()))
                .build();

        Object result = executor.execute(
                Map.of("firstName", "Ada", "lastName", "Lovelace"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of("fullName", "Ada Lovelace"));
    }

    @Test
    void executeUsesPluginMappingForOneLevelArrayChildren() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        step("/files", "files", FieldTypeEnum.ARRAY),
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                        step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING)))
                .build();

        Object result = executor.execute(
                Map.of(
                        "id", 1001,
                        "files", List.of(
                                Map.of("fileId", "f-1", "fileName", "license.pdf", "fileUrl", "https://example.com/1.pdf"),
                                Map.of("fileId", "f-2", "fileName", "apply.pdf", "fileUrl", "https://example.com/2.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "id", 1001,
                "files", List.of(
                        Map.of("fileId", "f-1", "fileName", "license.pdf"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))));
    }

    @Test
    void executePluginMappingPreservesCollectionItemIndexesWhenChildFieldIsMissing() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                        step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING)))
                .build();

        Object result = executor.execute(
                Map.of("files", List.of(
                        Map.of("fileId", "f-1"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "files", List.of(
                        Map.of("fileId", "f-1"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))));
    }

    @Test
    void executePluginMappingAppliesCollectionChildDefaultByItemIndex() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/files/fileName")
                                .targetFieldCode("files.fileName")
                                .targetFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                                .required(false)
                                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                                .build()))
                .build();

        Object result = executor.execute(
                Map.of("files", List.of(
                        Map.of("fileId", "f-1", "fileName", ""),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "files", List.of(
                        Map.of("fileId", "f-1", "fileName", "UNKNOWN"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))));
    }

    @Test
    void executePluginMappingRejectsMissingRequiredField() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/objectId")
                        .targetFieldCode("objectId")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(true)
                        .build()))
                .build();

        assertThatThrownBy(() -> executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan))
                .hasMessageContaining("缺少必填字段: objectId");
    }

    @Test
    void executePluginMappingRejectsMissingRequiredFieldBeforeDefaultValue() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/objectId")
                        .targetFieldCode("objectId")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(true)
                        .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                        .build()))
                .build();

        assertThatThrownBy(() -> executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan))
                .hasMessageContaining("缺少必填字段: objectId");
    }

    @Test
    void executePluginMappingAggregatesMissingRequiredFieldsLikeResolver() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        MappingFieldStep.builder()
                                .sourceFieldPath("/objectId")
                                .targetFieldCode("objectId")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(true)
                                .build(),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/projectCode")
                                .targetFieldCode("projectCode")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(true)
                                .build()))
                .build();

        assertThatThrownBy(() -> executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan))
                .hasMessageContaining("缺少必填字段: objectId, projectCode");
    }

    @Test
    void executePluginMappingKeepsRequiredEmptyStringWithoutDefaultLikeResolver() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/objectId")
                        .targetFieldCode("objectId")
                        .targetFieldType(FieldTypeEnum.STRING.getCode())
                        .required(true)
                        .build()))
                .build();

        Object result = executor.execute(Map.of("objectId", ""), SchemaFieldTypeEnum.JSON, plan);

        assertThat(result).isEqualTo(Map.of("objectId", ""));
    }

    @Test
    void executePluginMappingRejectsMissingRequiredCollectionChildField() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/files/fileName")
                        .targetFieldCode("files.fileName")
                        .targetFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .required(true)
                        .build()))
                .build();

        assertThatThrownBy(() -> executor.execute(
                Map.of("files", List.of(
                        Map.of("fileId", "f-1"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan))
                .hasMessageContaining("缺少必填字段: files.fileName (item 0)");
    }

    @Test
    void executePluginMappingAggregatesMissingRequiredCollectionChildFieldsLikeResolver() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(MappingFieldStep.builder()
                        .sourceFieldPath("/files/fileName")
                        .targetFieldCode("files.fileName")
                        .targetFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .required(true)
                        .build()))
                .build();

        assertThatThrownBy(() -> executor.execute(
                Map.of("files", List.of(
                        Map.of("fileId", "f-1"),
                        Map.of("fileId", "f-2"))),
                SchemaFieldTypeEnum.JSON,
                plan))
                .hasMessageContaining("缺少必填字段: files.fileName (item 0), files.fileName (item 1)");
    }

    @Test
    void executePluginMappingRejectsInvalidJsonStringLikeResolver() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(step("/objectId", "objectId", FieldTypeEnum.STRING)))
                .build();

        assertThatThrownBy(() -> executor.execute("{invalid", SchemaFieldTypeEnum.JSON, plan))
                .hasMessageContaining("解析JSON数据失败");
    }

    @Test
    void executePluginMappingBuildsDefaultCollectionItemWhenCollectionIsMissing() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/files", "files", FieldTypeEnum.ARRAY),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/files/fileName")
                                .targetFieldCode("files.fileName")
                                .targetFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                                .required(false)
                                .defaultValueRule(DefaultValueRule.staticValue("UNKNOWN"))
                                .build()))
                .build();

        Object result = executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan);

        assertThat(result).isEqualTo(Map.of(
                "files", List.of(Map.of("fileName", "UNKNOWN"))));
    }

    @Test
    void executePluginMappingClearsCollectionItemWhenIdChildIsMappedAfterOtherChildren() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING),
                        step("/files/id", "files.id", FieldTypeEnum.ARRAY_STRING)))
                .build();

        Object result = executor.execute(
                Map.of("files", List.of(Map.of("id", "f-1", "fileName", "license.pdf"))),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result).isEqualTo(Map.of(
                "files", List.of(Map.of("id", "f-1"))));
    }

    @Test
    void executeUsesPluginMappingForJsonArrayBody() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        MappingFieldStep.builder()
                                .sourceFieldPath("/status")
                                .targetFieldCode("status")
                                .targetFieldType(FieldTypeEnum.STRING.getCode())
                                .required(false)
                                .mappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                                .valueMapping(Map.of("1", "DONE"))
                                .build()))
                .build();

        Object result = executor.execute(
                List.of(
                        Map.of("id", 1001, "status", "1"),
                        Map.of("id", 1002, "status", "2")),
                SchemaFieldTypeEnum.JSON_ARRAY,
                plan);

        assertThat(result).isEqualTo(List.of(
                Map.of("id", 1001, "status", "DONE"),
                Map.of("id", 1002)));
    }

    @Test
    void executePluginMappingRebuildsNestedCollectionForJsonArrayRowsLikeResolver() {
        CompiledMappingPlan plan = CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(List.of(
                        step("/id", "id", FieldTypeEnum.NUMBER),
                        step("/files", "files", FieldTypeEnum.ARRAY),
                        step("/files/fileId", "files.fileId", FieldTypeEnum.ARRAY_STRING),
                        step("/files/fileName", "files.fileName", FieldTypeEnum.ARRAY_STRING)))
                .build();

        Object result = executor.execute(
                List.of(
                        Map.of("id", 1001, "files", List.of(
                                Map.of("fileId", "f-1", "fileName", "license.pdf"),
                                Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                        Map.of("id", 1002, "files", List.of(
                                Map.of("fileId", "f-3", "fileName", "archive.pdf")))),
                SchemaFieldTypeEnum.JSON_ARRAY,
                plan);

        assertThat(result).isEqualTo(List.of(
                Map.of(
                        "id", 1001,
                        "files", List.of(
                                Map.of("fileId", "f-1", "fileName", "license.pdf"),
                                Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                Map.of(
                        "id", 1002,
                        "files", List.of(
                                Map.of("fileId", "f-3", "fileName", "archive.pdf")))));
    }

    @Test
    void executeWithTraceUsesRulesCompiledFromTransformExpr() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setMappingMode(MappingModeEnum.ADVANCED.getCode())
                .setTransformExpr("""
                        {
                          "conditionRule": {
                            "leftPath": "/status",
                            "operator": "EQ",
                            "rightValue": "PAID"
                          },
                          "composeRule": {
                            "type": "TEMPLATE",
                            "sourceFieldPaths": ["/firstName", "/lastName"],
                            "template": "${firstName} ${lastName}"
                          }
                        }
                        """)
                .setSourceField(new ApiRequestField().setFieldPath("/firstName"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("fullName")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));
        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        MappingExecutionResult result = executor.executeWithTrace(
                Map.of("status", "PAID", "firstName", "Ada", "lastName", "Lovelace"),
                SchemaFieldTypeEnum.JSON,
                plan);

        assertThat(result.body()).isEqualTo(Map.of("fullName", "Ada Lovelace"));
        assertThat(result.traces())
                .extracting(MappingTrace::isConditionMatched,
                        MappingTrace::isComposeApplied,
                        MappingTrace::getFinalValue)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(true, true, "Ada Lovelace"));
    }

    private static MappingFieldStep step(String sourcePath, String targetFieldCode, FieldTypeEnum type) {
        return MappingFieldStep.builder()
                .sourceFieldPath(sourcePath)
                .targetFieldCode(targetFieldCode)
                .targetFieldType(type.getCode())
                .required(false)
                .build();
    }

    private static FieldMapping fieldMapping(String sourcePath, String targetFieldCode, FieldTypeEnum type) {
        return new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath(sourcePath))
                .setTargetField(new ApiRequestField()
                        .setFieldCode(targetFieldCode)
                        .setFieldType(type.getCode())
                        .setRequired(false));
    }
}
