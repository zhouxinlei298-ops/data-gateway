package org.apollo.data.gateway.infrastructure.framework.mapping;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingResolverCompatibilityTest {

    private final MappingPlanExecutor executor = new MappingPlanExecutor();

    @Test
    void pluginMappingMatchesResolverForFlatFieldsDefaultValueAndValueMapping() {
        List<DataFieldMapping> mappings = List.of(
                field("objectId", "/id", FieldTypeEnum.NUMBER),
                field("projectCode", "/projectCode", FieldTypeEnum.STRING),
                DataFieldMapping.builder()
                        .paramCode("subjectType")
                        .paramPath("/subjectType")
                        .paramType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .valueMapping(Map.of("1", "ENTERPRISE"))
                        .build(),
                DataFieldMapping.builder()
                        .paramCode("sourceSystem")
                        .paramPath("/sourceSystem")
                        .paramType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .defaultValue("UNKNOWN")
                        .build());
        Map<String, Object> sourceBody = Map.of(
                "id", 1001,
                "projectCode", "P-001",
                "subjectType", "1");

        assertCompatibleObjectMapping(sourceBody, mappings);
    }

    @Test
    void pluginMappingMatchesResolverForOneLevelCollectionFields() {
        List<DataFieldMapping> mappings = List.of(
                field("id", "/id", FieldTypeEnum.NUMBER),
                field("socialCreditCode", "/socialCreditCode", FieldTypeEnum.STRING),
                field("files", "/files", FieldTypeEnum.ARRAY),
                field("files.fileId", "/files/fileId", FieldTypeEnum.ARRAY_STRING),
                field("files.fileName", "/files/fileName", FieldTypeEnum.ARRAY_STRING),
                field("files.fileUrl", "/files/fileUrl", FieldTypeEnum.ARRAY_STRING));
        Map<String, Object> sourceBody = Map.of(
                "id", 1001,
                "socialCreditCode", "91330000MA",
                "files", List.of(
                        Map.of("fileId", "f-1", "fileName", "license.pdf", "fileUrl", "https://example.com/1.pdf"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf", "fileUrl", "https://example.com/2.pdf")));

        assertCompatibleObjectMapping(sourceBody, mappings);
    }

    @Test
    void pluginMappingMatchesResolverForCollectionChildDefaultAndMissingItemIndexes() {
        List<DataFieldMapping> mappings = List.of(
                field("files", "/files", FieldTypeEnum.ARRAY),
                field("files.fileId", "/files/fileId", FieldTypeEnum.ARRAY_STRING),
                DataFieldMapping.builder()
                        .paramCode("files.fileName")
                        .paramPath("/files/fileName")
                        .paramType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .required(false)
                        .defaultValue("UNKNOWN")
                        .build());
        Map<String, Object> sourceBody = Map.of("files", List.of(
                Map.of("fileId", "f-1", "fileName", ""),
                Map.of("fileId", "f-2")));

        assertCompatibleObjectMapping(sourceBody, mappings);
    }

    @Test
    void pluginMappingMatchesResolverForCollectionDefaultWhenCollectionIsMissing() {
        List<DataFieldMapping> mappings = List.of(
                field("files", "/files", FieldTypeEnum.ARRAY),
                DataFieldMapping.builder()
                        .paramCode("files.fileName")
                        .paramPath("/files/fileName")
                        .paramType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .required(false)
                        .defaultValue("UNKNOWN")
                        .build());

        assertCompatibleObjectMapping(Map.of(), mappings);
    }

    @Test
    void pluginMappingMatchesResolverForCollectionIdChildOverride() {
        List<DataFieldMapping> mappings = List.of(
                field("files", "/files", FieldTypeEnum.ARRAY),
                field("files.fileName", "/files/fileName", FieldTypeEnum.ARRAY_STRING),
                field("files.id", "/files/id", FieldTypeEnum.ARRAY_STRING));
        Map<String, Object> sourceBody = Map.of("files", List.of(
                Map.of("id", "f-1", "fileName", "license.pdf")));

        assertCompatibleObjectMapping(sourceBody, mappings);
    }

    @Test
    void pluginMappingMatchesResolverWhenCollectionObjectIdMapsToTargetId() {
        List<DataFieldMapping> mappings = List.of(
                field("organizationList", "/organizationList", FieldTypeEnum.ARRAY),
                field("organizationList.id", "/organizationList/objectId", FieldTypeEnum.ARRAY_STRING),
                field("organizationList.type", "/organizationList/type", FieldTypeEnum.ARRAY_STRING),
                field("organizationList.typeName", "/organizationList/typeName", FieldTypeEnum.ARRAY_STRING),
                field("organizationList.name", "/organizationList/name", FieldTypeEnum.ARRAY_STRING));
        Map<String, Object> sourceBody = Map.of(
                "id", "2061388366171742209",
                "userCode", "62a7a9c42d5f4d9fa562cba4ebefc12a",
                "organizationList", List.of(Map.of(
                        "id", "913303827420145833",
                        "type", "proprietor_unit",
                        "typeName", "业主单位",
                        "name", "乐清经济开发区投资发展有限公司",
                        "objectId", "2061388105713852418")));

        Object pluginResult = executor.execute(sourceBody, SchemaFieldTypeEnum.JSON, pluginPlan(mappings));

        assertThat(pluginResult).isEqualTo(DataMappingRequestResolver.parseJsonToMap(sourceBody, mappings));
        assertThat(pluginResult).isEqualTo(Map.of(
                "organizationList", List.of(Map.of(
                        "id", "2061388105713852418",
                        "type", "proprietor_unit",
                        "typeName", "业主单位",
                        "name", "乐清经济开发区投资发展有限公司"))));
    }

    @Test
    void pluginMappingMatchesResolverForRequiredFieldAggregation() {
        List<DataFieldMapping> mappings = List.of(
                requiredField("objectId", "/objectId", FieldTypeEnum.STRING),
                requiredField("projectCode", "/projectCode", FieldTypeEnum.STRING));
        CompiledMappingPlan plan = pluginPlan(mappings);

        assertThatThrownBy(() -> DataMappingRequestResolver.parseJsonToMap(Map.of(), mappings))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("缺少必填字段: objectId, projectCode");
        assertThatThrownBy(() -> executor.execute(Map.of(), SchemaFieldTypeEnum.JSON, plan))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("缺少必填字段: objectId, projectCode");
    }

    @Test
    void pluginMappingMatchesResolverForRequiredCollectionChildItemIndexes() {
        List<DataFieldMapping> mappings = List.of(
                field("files", "/files", FieldTypeEnum.ARRAY),
                requiredField("files.fileName", "/files/fileName", FieldTypeEnum.ARRAY_STRING));
        Map<String, Object> sourceBody = Map.of("files", List.of(
                Map.of("fileId", "f-1"),
                Map.of("fileId", "f-2")));
        CompiledMappingPlan plan = pluginPlan(mappings);

        assertThatThrownBy(() -> DataMappingRequestResolver.parseJsonToMap(sourceBody, mappings))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("缺少必填字段: files.fileName (item 0), files.fileName (item 1)");
        assertThatThrownBy(() -> executor.execute(sourceBody, SchemaFieldTypeEnum.JSON, plan))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("缺少必填字段: files.fileName (item 0), files.fileName (item 1)");
    }

    @Test
    void pluginMappingMatchesResolverForRequiredEmptyStringWithoutDefault() {
        List<DataFieldMapping> mappings = List.of(requiredField("objectId", "/objectId", FieldTypeEnum.STRING));
        Map<String, Object> sourceBody = Map.of("objectId", "");

        assertCompatibleObjectMapping(sourceBody, mappings);
    }

    @Test
    void pluginMappingValueMappingModeDoesNotFallbackToOriginalValueForJsonArrayRows() {
        List<DataFieldMapping> mappings = List.of(
                field("id", "/id", FieldTypeEnum.NUMBER),
                DataFieldMapping.builder()
                        .paramCode("status")
                        .paramPath("/status")
                        .paramType(FieldTypeEnum.STRING.getCode())
                        .required(false)
                        .valueMapping(Map.of("1", "DONE"))
                        .build());
        List<Map<String, Object>> sourceBody = List.of(
                Map.of("id", 1001, "status", "1"),
                Map.of("id", 1002, "status", "2"));

        Object pluginResult = executor.execute(sourceBody, SchemaFieldTypeEnum.JSON_ARRAY, pluginPlan(mappings));

        assertThat(pluginResult).isEqualTo(List.of(
                Map.of("id", 1001, "status", "DONE"),
                Map.of("id", 1002)));
        assertThat(DataMappingRequestResolver.parseJsonToList(sourceBody, mappings))
                .as("VALUE_MAPPING 新语义不再复用旧 resolver 未命中时回退原值的行为")
                .isNotEqualTo(pluginResult);
    }

    @Test
    void pluginMappingAvoidsResolverStateLeakForNestedCollectionsInJsonArrayRows() {
        List<DataFieldMapping> mappings = List.of(
                field("id", "/id", FieldTypeEnum.NUMBER),
                field("files", "/files", FieldTypeEnum.ARRAY),
                field("files.fileId", "/files/fileId", FieldTypeEnum.ARRAY_STRING),
                field("files.fileName", "/files/fileName", FieldTypeEnum.ARRAY_STRING));
        List<Map<String, Object>> sourceBody = List.of(
                Map.of("id", 1001, "files", List.of(
                        Map.of("fileId", "f-1", "fileName", "license.pdf"),
                        Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                Map.of("id", 1002, "files", List.of(
                        Map.of("fileId", "f-3", "fileName", "archive.pdf"))));

        Object pluginResult = executor.execute(sourceBody, SchemaFieldTypeEnum.JSON_ARRAY, pluginPlan(mappings));

        assertThat(pluginResult).isEqualTo(List.of(
                Map.of(
                        "id", 1001,
                        "files", List.of(
                                Map.of("fileId", "f-1", "fileName", "license.pdf"),
                                Map.of("fileId", "f-2", "fileName", "apply.pdf"))),
                Map.of(
                        "id", 1002,
                        "files", List.of(
                                Map.of("fileId", "f-3", "fileName", "archive.pdf")))));
        assertThat(DataMappingRequestResolver.parseJsonToList(sourceBody, mappings))
                .as("旧 resolver 复用 collectionData，会把上一行集合项残留到下一行；插件链路不复刻该历史缺陷")
                .isNotEqualTo(pluginResult);
    }

    private void assertCompatibleObjectMapping(Map<String, Object> sourceBody, List<DataFieldMapping> mappings) {
        Object resolverResult = DataMappingRequestResolver.parseJsonToMap(sourceBody, mappings);
        Object pluginResult = executor.execute(sourceBody, SchemaFieldTypeEnum.JSON, pluginPlan(mappings));

        assertThat(pluginResult).isEqualTo(resolverResult);
    }

    private void assertCompatibleArrayMapping(List<Map<String, Object>> sourceBody, List<DataFieldMapping> mappings) {
        Object resolverResult = DataMappingRequestResolver.parseJsonToList(sourceBody, mappings);
        Object pluginResult = executor.execute(sourceBody, SchemaFieldTypeEnum.JSON_ARRAY, pluginPlan(mappings));

        assertThat(pluginResult).isEqualTo(resolverResult);
    }

    private CompiledMappingPlan pluginPlan(List<DataFieldMapping> mappings) {
        return CompiledMappingPlan.builder()
                .mappingId(10L)
                .pluginMappingEnabled(true)
                .steps(mappings.stream()
                        .map(this::step)
                        .toList())
                .build();
    }

    private MappingFieldStep step(DataFieldMapping mapping) {
        return MappingFieldStep.builder()
                .sourceFieldPath(mapping.getParamPath())
                .targetFieldCode(mapping.getParamCode())
                .targetFieldType(mapping.getParamType())
                .required(Boolean.TRUE.equals(mapping.getRequired()))
                .mappingMode(mapping.getValueMapping() == null || mapping.getValueMapping().isEmpty()
                        ? MappingModeEnum.SOURCE_VALUE.getCode()
                        : MappingModeEnum.VALUE_MAPPING.getCode())
                .defaultValueRule(toStaticDefaultValueRule(mapping.getDefaultValue()))
                .valueMapping(mapping.getValueMapping())
                .build();
    }

    private DefaultValueRule toStaticDefaultValueRule(String defaultValue) {
        return defaultValue == null || defaultValue.isEmpty() ? null : DefaultValueRule.staticValue(defaultValue);
    }

    private static DataFieldMapping field(String code, String path, FieldTypeEnum type) {
        return DataFieldMapping.builder()
                .paramCode(code)
                .paramPath(path)
                .paramType(type.getCode())
                .required(false)
                .build();
    }

    private static DataFieldMapping requiredField(String code, String path, FieldTypeEnum type) {
        return DataFieldMapping.builder()
                .paramCode(code)
                .paramPath(path)
                .paramType(type.getCode())
                .required(true)
                .build();
    }
}
