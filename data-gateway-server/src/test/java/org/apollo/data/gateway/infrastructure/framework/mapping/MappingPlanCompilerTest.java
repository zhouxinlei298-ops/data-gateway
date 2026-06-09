package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MappingPlanCompilerTest {

    @Test
    void compilePreservesCurrentFieldPathAndTargetFieldMetadata() {
        MappingPlanCompiler compiler = new MappingPlanCompiler();
        FieldMapping mapping = new FieldMapping()
                .setSourceField(new ApiRequestField().setFieldPath("/files/fileId"))
                .setTargetField(new ApiRequestField()
                        .setFieldCode("files.fileId")
                        .setFieldType(FieldTypeEnum.ARRAY_STRING.getCode())
                        .setRequired(false)
                        .setDefaultValue("UNKNOWN")
                        .setValueMapping(Map.of("1", "FILE_ONE")));

        CompiledMappingPlan plan = compiler.compile(10L, List.of(mapping));

        assertThat(plan.getMappingId()).isEqualTo(10L);
        assertThat(plan.getSteps()).hasSize(1);
        MappingFieldStep step = plan.getSteps().getFirst();
        assertThat(step.getSourceFieldPath()).isEqualTo("/files/fileId");
        assertThat(step.getTargetCode()).isEqualTo("files.fileId");
        assertThat(step.getTargetTypeCode()).isEqualTo(FieldTypeEnum.ARRAY_STRING.getCode());
        assertThat(step.isRequired()).isFalse();
        assertThat(step.getDefaultValue()).isEqualTo("UNKNOWN");
        assertThat(step.getValueMapping()).containsEntry("1", "FILE_ONE");
    }
}
