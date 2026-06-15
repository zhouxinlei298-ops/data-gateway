package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.mapping.MappingRule;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MappingPlanCompilerTest {

    @Test
    void compilePreservesCurrentFieldPathAndTargetFieldMetadata() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setValueMapping(Map.of("1", "FILE_ONE"))
                .setSourceField(new ApiRequestField().setFieldPath("/files/fileId"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("files.fileId")
                        .setFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .setDefaultValue("SHOULD_NOT_COMPILE_TO_RULE")
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.getMappingId()).isEqualTo(10L);
        assertThat(plan.getSteps()).hasSize(1);
        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getSourceFieldPath()).isEqualTo("/files/fileId");
        assertThat(step.getTargetFieldCode()).isEqualTo("files.fileId");
        assertThat(step.getTargetFieldType()).isEqualTo(FieldTypeEnum.ARRAY_STRING.getCode());
        assertThat(step.isRequired()).isFalse();
        assertThat(step.getDefaultValueRule()).isNull();
        assertThat(step.getValueMapping()).containsEntry("1", "FILE_ONE");
    }

    @Test
    void compileParsesMappingRulesFromTransformExpr() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setTransformExpr("""
                        {
                          "conditionRule": {
                            "leftPath": "/status",
                            "operator": "EQ",
                            "rightValue": "PAID"
                          },
                          "defaultValueRule": {
                            "type": "STATIC",
                            "value": "UNKNOWN"
                          },
                          "composeRule": {
                            "type": "TEMPLATE",
                            "sourceFieldPaths": ["/firstName", "/lastName"],
                            "template": "${firstName} ${lastName}"
                          },
                          "typeConversionRule": {
                            "type": "DATE_FORMAT",
                            "sourcePattern": "yyyyMMdd",
                            "targetPattern": "yyyy-MM-dd"
                          }
                        }
                        """)
                .setSourceField(new ApiRequestField().setFieldPath("/firstName"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("fullName")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getConditionRule().getLeftPath()).isEqualTo("/status");
        assertThat(step.getConditionRule().getOperator()).isEqualTo(MappingConditionOperator.EQ);
        assertThat(step.getConditionRule().getRightValue()).isEqualTo("PAID");
        assertThat(step.getDefaultValueRule().getType()).isEqualTo(DefaultValueType.STATIC);
        assertThat(step.getDefaultValueRule().getValue()).isEqualTo("UNKNOWN");
        assertThat(step.getComposeRule().getType()).isEqualTo(ComposeRuleType.TEMPLATE);
        assertThat(step.getComposeRule().getSourceFieldPaths()).containsExactly("/firstName", "/lastName");
        assertThat(step.getComposeRule().getTemplate()).isEqualTo("${firstName} ${lastName}");
        assertThat(step.getTypeConversionRule().getType()).isEqualTo(TypeConversionType.DATE_FORMAT);
        assertThat(step.getTypeConversionRule().getSourcePattern()).isEqualTo("yyyyMMdd");
        assertThat(step.getTypeConversionRule().getTargetPattern()).isEqualTo("yyyy-MM-dd");
    }

    @Test
    void compileMergesReusableMappingRulesFromFieldMapping() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath("/firstName"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("fullName")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false))
                .setDefaultRule(mappingRule("DEFAULT", """
                        {"type":"STATIC","value":"UNKNOWN"}
                        """))
                .setConditionRule(mappingRule("CONDITION", """
                        {"leftPath":"/status","operator":"EQ","rightValue":"PAID"}
                        """))
                .setComposeRule(mappingRule("COMPOSE", """
                        {"type":"TEMPLATE","sourceFieldPaths":["/firstName","/lastName"],"template":"${firstName} ${lastName}"}
                        """))
                .setTypeConversionRule(mappingRule("TYPE_CONVERSION", """
                        {"type":"DATE_FORMAT","sourcePattern":"yyyyMMdd","targetPattern":"yyyy-MM-dd"}
                        """));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getDefaultValueRule().getType()).isEqualTo(DefaultValueType.STATIC);
        assertThat(step.getDefaultValueRule().getValue()).isEqualTo("UNKNOWN");
        assertThat(step.getConditionRule().getLeftPath()).isEqualTo("/status");
        assertThat(step.getConditionRule().getOperator()).isEqualTo(MappingConditionOperator.EQ);
        assertThat(step.getConditionRule().getRightValue()).isEqualTo("PAID");
        assertThat(step.getComposeRule().getType()).isEqualTo(ComposeRuleType.TEMPLATE);
        assertThat(step.getComposeRule().getSourceFieldPaths()).containsExactly("/firstName", "/lastName");
        assertThat(step.getComposeRule().getTemplate()).isEqualTo("${firstName} ${lastName}");
        assertThat(step.getTypeConversionRule().getType()).isEqualTo(TypeConversionType.DATE_FORMAT);
        assertThat(step.getTypeConversionRule().getSourcePattern()).isEqualTo("yyyyMMdd");
        assertThat(step.getTypeConversionRule().getTargetPattern()).isEqualTo("yyyy-MM-dd");
    }

    @Test
    void compilePrefersTransformExprSnapshotOverReusableRuleTemplates() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setTransformExpr("""
                        {
                          "defaultValueRule": {
                            "type": "STATIC",
                            "value": "SNAPSHOT"
                          },
                          "conditionRule": {
                            "leftPath": "/payStatus",
                            "operator": "EQ",
                            "rightValue": "PAID"
                          },
                          "composeRule": {
                            "type": "TEMPLATE",
                            "sourceFieldPaths": ["/firstName", "/lastName"],
                            "template": "${firstName} ${lastName}"
                          },
                          "typeConversionRule": {
                            "type": "DATE_FORMAT",
                            "sourcePattern": "yyyyMMdd",
                            "targetPattern": "yyyy-MM-dd"
                          }
                        }
                        """)
                .setSourceField(new ApiRequestField().setFieldPath("/payStatus"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("fullName")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false))
                .setDefaultRule(mappingRule("DEFAULT", """
                        {"type":"STATIC","value":"TEMPLATE"}
                        """))
                .setConditionRule(mappingRule("CONDITION", """
                        {"leftPath":"${sourceFieldPath}","operator":"EQ","rightValue":"PAID"}
                        """))
                .setComposeRule(mappingRule("COMPOSE", """
                        {"type":"TEMPLATE","sourceFieldPaths":["${sourceFieldPaths}"],"template":"${firstName} ${lastName}"}
                        """))
                .setTypeConversionRule(mappingRule("TYPE_CONVERSION", """
                        {"type":"DATE_FORMAT","sourcePattern":"yyyy-MM-dd","targetPattern":"yyyyMMdd"}
                        """));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getDefaultValueRule().getValue()).isEqualTo("SNAPSHOT");
        assertThat(step.getConditionRule().getLeftPath()).isEqualTo("/payStatus");
        assertThat(step.getComposeRule().getSourceFieldPaths()).containsExactly("/firstName", "/lastName");
        assertThat(step.getTypeConversionRule().getSourcePattern()).isEqualTo("yyyyMMdd");
        assertThat(step.getTypeConversionRule().getTargetPattern()).isEqualTo("yyyy-MM-dd");
    }

    @Test
    void compileRejectsReusableRuleInWrongFieldSlot() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath("/status"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("status")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false))
                .setDefaultRule(mappingRule("CONDITION", """
                        {"leftPath":"/status","operator":"EQ","rightValue":"PAID"}
                        """));

        assertThatThrownBy(() -> compiler.compile(10L, List.of(mapping)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("映射规则类型不匹配");
    }

    @Test
    void compileRejectsUnknownMappingRuleConfigField() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setTransformExpr("""
                        {
                          "spel": "T(java.lang.Runtime).getRuntime().exec('whoami')"
                        }
                        """)
                .setSourceField(new ApiRequestField().setFieldPath("/id"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("id")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        assertThatThrownBy(() -> compiler.compile(10L, List.of(mapping)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("非法映射规则配置");
    }

    @Test
    void compileTreatsMissingMappingModeAsSourceValueAndEnablesPluginMapping() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath("/id"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("id")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        assertThat(plan.getSteps().getFirst().getMappingMode()).isEqualTo(MappingModeEnum.SOURCE_VALUE.getCode());
    }

    @Test
    void compileStaticValueModeEnablesPluginMapping() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setMappingMode(MappingModeEnum.STATIC_VALUE.getCode())
                .setStaticValue("ERP")
                .setTargetField(new ApiRequestField()
                        .setFieldCode("sourceSystem")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getMappingMode()).isEqualTo(MappingModeEnum.STATIC_VALUE.getCode());
        assertThat(step.getStaticValue()).isEqualTo("ERP");
    }

    @Test
    void compileExplicitSourceValueModeEnablesPluginMapping() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setMappingMode(MappingModeEnum.SOURCE_VALUE.getCode())
                .setSourceField(new ApiRequestField().setFieldPath("/id"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("id")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        assertThat(plan.getSteps().getFirst().getMappingMode()).isEqualTo(MappingModeEnum.SOURCE_VALUE.getCode());
    }

    @Test
    void compileExplicitValueMappingModeEnablesPluginMapping() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setMappingMode(MappingModeEnum.VALUE_MAPPING.getCode())
                .setValueMapping(Map.of("1", "PAID"))
                .setSourceField(new ApiRequestField().setFieldPath("/status"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("status")
                        .setFieldType(FieldTypeEnum.STRING.getCode())
                        .setRequired(false));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.isPluginMappingEnabled()).isTrue();
        assertThat(plan.getSteps().getFirst().getMappingMode()).isEqualTo(MappingModeEnum.VALUE_MAPPING.getCode());
    }

    private static MappingRule mappingRule(String ruleType, String ruleConfig) {
        return new MappingRule()
                .setRuleType(ruleType)
                .setRuleConfig(ruleConfig);
    }
}
