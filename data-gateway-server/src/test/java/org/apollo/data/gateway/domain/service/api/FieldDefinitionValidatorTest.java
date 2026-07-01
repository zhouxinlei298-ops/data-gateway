package org.apollo.data.gateway.domain.service.api;

import com.github.sparkzxl.core.support.ArgumentException;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.utils.FieldDefinitionValidator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FieldDefinitionValidatorTest {

    private final FieldDefinitionValidator validator = new FieldDefinitionValidator();

    @Test
    void validatesNormalFieldShape() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate("userCode", "/userCode", FieldTypeEnum.STRING.getCode()));
    }

    @Test
    void validatesObjectFieldShape() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate("user", "/user", FieldTypeEnum.OBJECT.getCode()));
    }

    @Test
    void validatesObjectChildFieldShape() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate("user.name", "/user/name", FieldTypeEnum.STRING.getCode()));
    }

    @Test
    void validatesCollectionChildFieldShape() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate(
                        "organizationList.id",
                        "/organizationList/objectId",
                        FieldTypeEnum.ARRAY_STRING.getCode()));
    }

    @Test
    void rejectsSourcePathWithoutLeadingSlash() {
        assertThatThrownBy(() -> validator.validate(
                        "userCode",
                        "userCode",
                        FieldTypeEnum.STRING.getCode()))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段路径必须以 / 开头");
    }

    @Test
    void treatsDataInfoAsNormalFieldName() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate("dataInfo", "/dataInfo", FieldTypeEnum.STRING.getCode()));
    }

    @Test
    void rejectsTooDeepFieldPath() {
        assertThatThrownBy(() -> validator.validate(
                        "files.meta.name",
                        "/files/meta/name",
                        FieldTypeEnum.ARRAY_STRING.getCode()))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("仅支持普通字段 /userCode 或一层对象/集合子字段");
    }

    @Test
    void rejectsNestedChildCodeWithoutDot() {
        assertThatThrownBy(() -> validator.validate(
                        "id",
                        "/organizationList/objectId",
                        FieldTypeEnum.ARRAY_STRING.getCode()))
                .isInstanceOf(ArgumentException.class)
                .hasMessageContaining("字段编码必须使用点号格式");
    }

    @Test
    void allowsArrayContainerFieldShape() {
        assertThatNoException()
                .isThrownBy(() -> validator.validate(
                        "organizationList",
                        "/organizationList",
                        FieldTypeEnum.ARRAY.getCode()));
    }
}
