package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

/**
 * 规则模板绑定参数名。
 */
public final class RuleTemplateBindingParams {

    public static final String SOURCE_FIELD_PATH = "sourceFieldPath";
    public static final String SOURCE_FIELD_PATHS = "sourceFieldPaths";

    public static String placeholder(String name) {
        return "${" + name + "}";
    }

    private RuleTemplateBindingParams() {
    }
}
