package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 字段类型转换规则。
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
}
