package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.TableField;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.MappingRuleUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.mapper.MappingRuleMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class FieldMappingPersistenceMetadataTest {

    @Test
    void mappingModeStaticValueAndTransformExprArePersistentColumns() throws Exception {
        assertPersistentColumn("mappingMode", "mapping_mode");
        assertPersistentColumn("staticValue", "static_value");
        assertPersistentColumn("transformExpr", "transform_expr");
    }

    @Test
    void valueMappingBelongsToFieldMapping() throws Exception {
        assertPersistentColumn("valueMappingId", "value_mapping_id");
        assertTransientField("valueMapping");

        assertDeclaredField(FieldMappingDTO.class, "valueMappingId");
        assertDeclaredField(FieldMappingSaveDTO.class, "valueMappingId");
        assertDeclaredField(FieldMappingUpdateDTO.class, "valueMappingId");
        assertDeclaredField(FieldMappingVO.class, "valueMappingId");
    }

    @Test
    void reusableRuleIdsBelongToFieldMapping() throws Exception {
        assertPersistentColumn("defaultRuleId", "default_rule_id");
        assertPersistentColumn("conditionRuleId", "condition_rule_id");
        assertPersistentColumn("composeRuleId", "compose_rule_id");
        assertPersistentColumn("typeConversionRuleId", "type_conversion_rule_id");
        assertTransientField("defaultRule");
        assertTransientField("conditionRule");
        assertTransientField("composeRule");
        assertTransientField("typeConversionRule");

        assertDeclaredField(FieldMappingDTO.class, "defaultRuleId");
        assertDeclaredField(FieldMappingSaveDTO.class, "conditionRuleId");
        assertDeclaredField(FieldMappingUpdateDTO.class, "composeRuleId");
        assertDeclaredField(FieldMappingVO.class, "typeConversionRuleId");
    }

    @Test
    void reusableMappingRuleModelsExposeRuleConfigAndTemplateParams() throws Exception {
        assertPersistentColumn(MappingRule.class, "templateParams", "template_params");
        assertDeclaredField(MappingRule.class, "ruleConfig");
        assertDeclaredField(MappingRule.class, "templateParams");
        assertDeclaredField(MappingRuleDTO.class, "ruleConfig");
        assertDeclaredField(MappingRuleDTO.class, "templateParams");
        assertDeclaredField(MappingRuleSaveDTO.class, "ruleConfig");
        assertDeclaredField(MappingRuleSaveDTO.class, "templateParams");
        assertDeclaredField(MappingRuleUpdateDTO.class, "ruleConfig");
        assertDeclaredField(MappingRuleUpdateDTO.class, "templateParams");
        assertDeclaredField(MappingRuleVO.class, "ruleConfig");
        assertDeclaredField(MappingRuleVO.class, "templateParams");
    }

    @Test
    void reusableMappingRuleIsGlobalConfiguration() throws IOException {
        String sql = Files.readString(Path.of("../docs/sql/2026-06-11-mapping-rule.sql"));
        InterceptorIgnore interceptorIgnore = MappingRuleMapper.class.getAnnotation(InterceptorIgnore.class);

        assertNoDeclaredField(MappingRule.class, "tenantId");
        assertNoDeclaredField(MappingRuleVO.class, "tenantId");
        assertThat(sql).doesNotContain("tenant_id");
        assertThat(sql).contains("template_params");
        assertThat(interceptorIgnore).isNotNull();
        assertThat(interceptorIgnore.tenantLine()).isEqualTo("true");
    }

    @Test
    void apiRequestFieldModelsDoNotExposeValueMapping() {
        assertNoDeclaredField(ApiRequestField.class, "valueMappingId");
        assertNoDeclaredField(ApiRequestField.class, "valueMapping");
        assertNoDeclaredField(ApiRequestFieldSaveDTO.class, "valueMappingId");
        assertNoDeclaredField(ApiRequestFieldUpdateDTO.class, "valueMappingId");
        assertNoDeclaredField(ApiRequestFieldVO.class, "valueMappingId");
    }

    @Test
    void fieldMappingModelsDoNotExposeDerivedMappingType() {
        assertNoDeclaredField(FieldMapping.class, "mappingType");
        assertNoDeclaredField(FieldMappingDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingSaveDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingUpdateDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingVO.class, "mappingType");
    }

    @Test
    void valueMappingMigrationSetsMappingMode() throws IOException {
        String sql = Files.readString(Path.of("../docs/sql/2026-06-10-field-mapping-mode.sql"));

        assertThat(sql).contains("fm.mapping_mode = 'VALUE_MAPPING'");
    }

    private static void assertPersistentColumn(String fieldName, String columnName) throws NoSuchFieldException {
        assertPersistentColumn(FieldMapping.class, fieldName, columnName);
    }

    private static void assertPersistentColumn(Class<?> modelType, String fieldName, String columnName) throws NoSuchFieldException {
        Field field = modelType.getDeclaredField(fieldName);
        TableField tableField = field.getAnnotation(TableField.class);

        assertThat(tableField).isNotNull();
        assertThat(tableField.exist()).isTrue();
        assertThat(tableField.value()).isEqualTo(columnName);
    }

    private static void assertTransientField(String fieldName) throws NoSuchFieldException {
        Field field = FieldMapping.class.getDeclaredField(fieldName);
        TableField tableField = field.getAnnotation(TableField.class);

        assertThat(tableField).isNotNull();
        assertThat(tableField.exist()).isFalse();
    }

    private static void assertDeclaredField(Class<?> modelType, String fieldName) {
        assertThat(Arrays.stream(modelType.getDeclaredFields())
                .anyMatch(field -> field.getName().equals(fieldName)))
                .isTrue();
    }

    private static void assertNoDeclaredField(Class<?> modelType, String fieldName) {
        assertThat(Arrays.stream(modelType.getDeclaredFields())
                .noneMatch(field -> field.getName().equals(fieldName)))
                .isTrue();
    }
}
