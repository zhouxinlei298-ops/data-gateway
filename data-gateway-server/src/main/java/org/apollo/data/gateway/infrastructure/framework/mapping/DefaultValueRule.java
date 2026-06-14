package org.apollo.data.gateway.infrastructure.framework.mapping;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;

import java.io.Serial;
import java.io.Serializable;

/**
 * <p>
 * 字段默认值规则。
 * </p>
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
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

    /**
     * 创建静态默认值规则。
     *
     * @param value 缺值时使用的固定默认值
     * @return 静态默认值规则
     */
    public static DefaultValueRule staticValue(String value) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.STATIC)
                .value(value)
                .build();
    }

    /**
     * 创建兼容字段映射 defaultValue 的默认值规则。
     *
     * @param value 字段映射上配置的默认值
     * @return 字段映射默认值规则
     */
    public static DefaultValueRule fieldMappingValue(String value) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.FIELD_MAPPING)
                .value(value)
                .build();
    }

    /**
     * 创建配置项默认值规则。
     *
     * @param key 受控配置键
     * @return 配置默认值规则
     */
    public static DefaultValueRule configValue(String key) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.CONFIG)
                .key(key)
                .build();
    }

    /**
     * 创建安全表达式默认值规则。
     *
     * @param expression 后端白名单表达式
     * @return 表达式默认值规则
     */
    public static DefaultValueRule expression(String expression) {
        return DefaultValueRule.builder()
                .type(DefaultValueType.EXPRESSION)
                .expression(expression)
                .build();
    }
}
