package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 内置条件映射插件。
 */
@Component
public class DefaultMappingConditionEvaluator implements MappingConditionEvaluator {

    private final MappingValueReader valueReader;

    public DefaultMappingConditionEvaluator() {
        this(new MappingValueReader());
    }

    public DefaultMappingConditionEvaluator(MappingValueReader valueReader) {
        this.valueReader = valueReader;
    }

    @Override
    public boolean supports(MappingConditionRule rule) {
        return rule != null && rule.getOperator() != null;
    }

    @Override
    public boolean shouldMap(MappingExecutionContext context, MappingFieldStep step) {
        MappingConditionRule rule = step.getConditionRule();
        Object leftValue = valueReader.readSourceValue(context, rule.getLeftPath());
        return switch (rule.getOperator()) {
            case EQ -> matches(leftValue, rule.getRightValue());
            case NE -> !matches(leftValue, rule.getRightValue());
            case EMPTY -> isEmpty(leftValue);
            case NOT_EMPTY -> !isEmpty(leftValue);
        };
    }

    private boolean matches(Object leftValue, String rightValue) {
        if (leftValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> matches(value, rightValue));
        }
        return leftValue == null
                ? rightValue == null
                : Objects.equals(String.valueOf(leftValue), rightValue);
    }

    private boolean isEmpty(Object value) {
        return value == null
                || (value instanceof String str && str.isEmpty())
                || (value instanceof List<?> list && list.isEmpty());
    }
}
