package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 字段类型转换规则。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
@Getter
@Builder
@Jacksonized
public class TypeConversionRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 2185680241919921044L;
    private final TypeConversionType type;
    private final String sourcePattern;
    private final String targetPattern;
    private final Integer scale;
    private final String roundingMode;
    private final List<String> trueValues;
    private final List<String> falseValues;
    private final String numberType;

    public static final class Fields {

        public static final String TYPE = "type";
        public static final String SOURCE_PATTERN = "sourcePattern";
        public static final String TARGET_PATTERN = "targetPattern";
        public static final String SCALE = "scale";
        public static final String ROUNDING_MODE = "roundingMode";
        public static final String TRUE_VALUES = "trueValues";
        public static final String FALSE_VALUES = "falseValues";
        public static final String NUMBER_TYPE = "numberType";

        private Fields() {
        }
    }
}
