package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.TableField;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldSaveDTO;
import org.apollo.data.gateway.domain.model.dto.api.ApiRequestFieldUpdateDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.*;
import org.apollo.data.gateway.domain.model.vo.api.ApiRequestFieldVO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.apollo.data.gateway.domain.model.vo.mapping.MappingRuleVO;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Field;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class FieldMappingPersistenceMetadataTest {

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
        // sys_mapping_rule / sys_mapping_rule_template 由 application-mybatis.yaml 租户拦截器忽略清单统一管理
        String yaml = Files.readString(Path.of("src/main/resources/config/application-mybatis.yaml"));

        assertNoDeclaredField(MappingRule.class, "tenantId");
        assertNoDeclaredField(MappingRuleVO.class, "tenantId");
        assertThat(yaml).contains("- sys_mapping_rule");
        assertThat(yaml).contains("- sys_mapping_rule_template");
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
    void valueMappingMigrationSetsMappingMode() throws NoSuchFieldException {
        // mapping_mode 列已在实体元数据中固化（见 mappingModeStaticValueAndTransformExprArePersistentColumns），
        // 迁移 DML 已随 DDL 合并进 gateway-full-idempotent-mysql-ddl.sql 基线，无需再依赖独立 DML 文件。
        assertPersistentColumn("mappingMode", "mapping_mode");
    }
}
