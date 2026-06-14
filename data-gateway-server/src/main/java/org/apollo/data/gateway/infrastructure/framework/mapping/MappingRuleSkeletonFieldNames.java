package org.apollo.data.gateway.infrastructure.framework.mapping;

/**
 * 映射规则骨架字段名协议常量。
 */
public final class MappingRuleSkeletonFieldNames {

    public static final String FIELD_TYPE = "type";
    public static final String FIELD_OPERATOR = "operator";
    public static final String FIELD_LEFT_PATH = "leftPath";
    public static final String PARAM_SOURCE_FIELD_PATH = "sourceFieldPath";
    public static final String PARAM_SOURCE_FIELD_PATHS = "sourceFieldPaths";
    public static final String PARAM_SEPARATOR = "separator";
    public static final String PARAM_RIGHT_VALUE = "rightValue";
    public static final String PARAM_TEMPLATE = "template";
    public static final String PARAM_VALUE = "value";
    public static final String PARAM_KEY = "key";
    public static final String PARAM_EXPRESSION = "expression";
    public static final String PARAM_SOURCE_PATTERN = "sourcePattern";
    public static final String PARAM_TARGET_PATTERN = "targetPattern";
    public static final String PARAM_SCALE = "scale";
    public static final String PARAM_ROUNDING_MODE = "roundingMode";
    public static final String PARAM_TRUE_VALUES = "trueValues";
    public static final String PARAM_FALSE_VALUES = "falseValues";
    public static final String PARAM_NUMBER_TYPE = "numberType";

    public static String placeholder(String name) {
        return "${" + name + "}";
    }

    private MappingRuleSkeletonFieldNames() {
    }
}
