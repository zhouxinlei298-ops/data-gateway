package org.apollo.data.gateway.infrastructure.entity.mapping;

import com.baomidou.mybatisplus.annotation.TableField;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingSaveDTO;
import org.apollo.data.gateway.domain.model.dto.mapping.FieldMappingUpdateDTO;
import org.apollo.data.gateway.domain.model.vo.mapping.FieldMappingVO;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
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
    void fieldMappingModelsDoNotExposeDerivedMappingType() {
        assertNoDeclaredField(FieldMapping.class, "mappingType");
        assertNoDeclaredField(FieldMappingDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingSaveDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingUpdateDTO.class, "mappingType");
        assertNoDeclaredField(FieldMappingVO.class, "mappingType");
    }

    private static void assertPersistentColumn(String fieldName, String columnName) throws NoSuchFieldException {
        Field field = FieldMapping.class.getDeclaredField(fieldName);
        TableField tableField = field.getAnnotation(TableField.class);

        assertThat(tableField).isNotNull();
        assertThat(tableField.exist()).isTrue();
        assertThat(tableField.value()).isEqualTo(columnName);
    }

    private static void assertNoDeclaredField(Class<?> modelType, String fieldName) {
        assertThat(Arrays.stream(modelType.getDeclaredFields())
                .noneMatch(field -> field.getName().equals(fieldName)))
                .isTrue();
    }
}
