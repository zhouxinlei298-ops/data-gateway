package org.apollo.data.gateway.infrastructure.framework.mapping.plugin.condition;

import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionOperator;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingConditionRule;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingExecutionContext;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingFieldStep;
import org.apollo.data.gateway.infrastructure.framework.mapping.MappingValueReader;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 内置条件映射插件。
 */
@Component
public class DefaultMappingConditionPlugin implements MappingConditionPlugin {

    private static final Set<MappingConditionOperator> SUPPORTED_OPERATORS = Set.of(
            MappingConditionOperator.EQ,
            MappingConditionOperator.NE,
            MappingConditionOperator.IN,
            MappingConditionOperator.NOT_IN,
            MappingConditionOperator.CONTAINS,
            MappingConditionOperator.NOT_CONTAINS,
            MappingConditionOperator.STARTS_WITH,
            MappingConditionOperator.ENDS_WITH,
            MappingConditionOperator.EMPTY,
            MappingConditionOperator.NOT_EMPTY
    );

    private final MappingValueReader valueReader;

    public DefaultMappingConditionPlugin() {
        this(new MappingValueReader());
    }

    public DefaultMappingConditionPlugin(MappingValueReader valueReader) {
        this.valueReader = valueReader;
    }

    @Override
    public boolean supports(MappingConditionRule rule) {
        return rule != null
                && rule.getOperator() != null
                && SUPPORTED_OPERATORS.contains(rule.getOperator());
    }

    @Override
    public boolean shouldMap(MappingExecutionContext context, MappingFieldStep step) {
        MappingConditionRule rule = step.getConditionRule();
        Object leftValue = valueReader.readSourceValue(context, rule.getLeftPath());
        return switch (rule.getOperator()) {
            case EQ -> matches(leftValue, rule.getRightValue());
            case NE -> !matches(leftValue, rule.getRightValue());
            case IN -> in(leftValue, rule.getRightValue());
            case NOT_IN -> !in(leftValue, rule.getRightValue());
            case CONTAINS -> contains(leftValue, rule.getRightValue());
            case NOT_CONTAINS -> !contains(leftValue, rule.getRightValue());
            case STARTS_WITH -> startsWith(leftValue, rule.getRightValue());
            case ENDS_WITH -> endsWith(leftValue, rule.getRightValue());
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

    private boolean in(Object leftValue, String rightValue) {
        Set<String> candidates = parseCandidates(rightValue);
        if (leftValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> in(value, rightValue));
        }
        return leftValue != null && candidates.contains(String.valueOf(leftValue));
    }

    private boolean contains(Object leftValue, String rightValue) {
        if (leftValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> contains(value, rightValue));
        }
        return leftValue != null
                && rightValue != null
                && String.valueOf(leftValue).contains(rightValue);
    }

    private boolean startsWith(Object leftValue, String rightValue) {
        if (leftValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> startsWith(value, rightValue));
        }
        return leftValue != null
                && rightValue != null
                && String.valueOf(leftValue).startsWith(rightValue);
    }

    private boolean endsWith(Object leftValue, String rightValue) {
        if (leftValue instanceof List<?> values) {
            return values.stream().anyMatch(value -> endsWith(value, rightValue));
        }
        return leftValue != null
                && rightValue != null
                && String.valueOf(leftValue).endsWith(rightValue);
    }

    private Set<String> parseCandidates(String rightValue) {
        if (rightValue == null || rightValue.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(rightValue.split(","))
                .map(String::trim)
                .filter(candidate -> !candidate.isEmpty())
                .collect(Collectors.toSet());
    }

    private boolean isEmpty(Object value) {
        return value == null
                || (value instanceof String str && str.isEmpty())
                || (value instanceof List<?> list && list.isEmpty());
    }
}
