package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;

/**
 * 字段默认值规则。
 */
@Getter
@Builder
@Jacksonized
public class DefaultValueRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1397034592322372964L;

    public static final class Fields {

        public static final String TYPE = "type";
        public static final String VALUE = "value";
        public static final String KEY = "key";
        public static final String EXPRESSION = "expression";

        private Fields() {
        }
    }

    private final DefaultValueType type;
    private final String value;
    private final String key;
    private final String expression;

    public static DefaultValueRule staticValue(String value) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.STATIC)
                .value(value)
                .build();
    }

    public static DefaultValueRule fieldMappingValue(String value) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.FIELD_MAPPING)
                .value(value)
                .build();
    }

    public static DefaultValueRule configValue(String key) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.CONFIG)
                .key(key)
                .build();
    }

    public static DefaultValueRule expression(String expression) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.EXPRESSION)
                .expression(expression)
                .build();
    }
}
