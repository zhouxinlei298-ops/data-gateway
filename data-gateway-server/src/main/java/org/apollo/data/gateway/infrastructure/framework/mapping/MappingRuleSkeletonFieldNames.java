package org.apollo.data.gateway.infrastructure.framework.mapping;

import org.apollo.data.gateway.infrastructure.framework.mapping.skeleton.RuleTemplateBindingParams;

/**
 * <p>
 * 映射规则字段名兼容入口。
 * </p>
 * @deprecated 稳定 JSON 字段名应引用对应规则类的 {@code Fields}，模板绑定参数应引用
 * {@link RuleTemplateBindingParams}。
 * 
 * @author zhouxinlei
 * @since 2026-06-14 11:08:15
 * @version 1.0
 */
@Deprecated(since = "1.0", forRemoval = false)
public final class MappingRuleSkeletonFieldNames {

    public static final String FIELD_TYPE = DefaultValueRule.Fields.TYPE;
    public static final String FIELD_OPERATOR = MappingConditionRule.Fields.OPERATOR;
    public static final String FIELD_LEFT_PATH = MappingConditionRule.Fields.LEFT_PATH;
    public static final String PARAM_SOURCE_FIELD_PATH = RuleTemplateBindingParams.SOURCE_FIELD_PATH;
    public static final String PARAM_SOURCE_FIELD_PATHS = RuleTemplateBindingParams.SOURCE_FIELD_PATHS;
    public static final String PARAM_SEPARATOR = ComposeRule.Fields.SEPARATOR;
    public static final String PARAM_RIGHT_VALUE = MappingConditionRule.Fields.RIGHT_VALUE;
    public static final String PARAM_TEMPLATE = ComposeRule.Fields.TEMPLATE;
    public static final String PARAM_VALUE = DefaultValueRule.Fields.VALUE;
    public static final String PARAM_KEY = DefaultValueRule.Fields.KEY;
    public static final String PARAM_EXPRESSION = DefaultValueRule.Fields.EXPRESSION;
    public static final String PARAM_SOURCE_PATTERN = TypeConversionRule.Fields.SOURCE_PATTERN;
    public static final String PARAM_TARGET_PATTERN = TypeConversionRule.Fields.TARGET_PATTERN;
    public static final String PARAM_SCALE = TypeConversionRule.Fields.SCALE;
    public static final String PARAM_ROUNDING_MODE = TypeConversionRule.Fields.ROUNDING_MODE;
    public static final String PARAM_TRUE_VALUES = TypeConversionRule.Fields.TRUE_VALUES;
    public static final String PARAM_FALSE_VALUES = TypeConversionRule.Fields.FALSE_VALUES;
    public static final String PARAM_NUMBER_TYPE = TypeConversionRule.Fields.NUMBER_TYPE;

    public static String placeholder(String name) {
        return RuleTemplateBindingParams.placeholder(name);
    }

    private MappingRuleSkeletonFieldNames() {
    }
}
