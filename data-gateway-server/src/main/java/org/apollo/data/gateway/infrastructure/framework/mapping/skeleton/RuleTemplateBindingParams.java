package org.apollo.data.gateway.infrastructure.framework.mapping.skeleton;

/**
 * <p>
 * 规则模板绑定参数名。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public final class RuleTemplateBindingParams {

    public static final String SOURCE_FIELD_PATH = "sourceFieldPath";
    public static final String SOURCE_FIELD_PATHS = "sourceFieldPaths";

    private RuleTemplateBindingParams() {
    }

    /**
     * 生成模板参数占位符文本。
     *
     * @param name 模板参数名
     * @return 形如 {@code ${name}} 的占位符
     */
    public static String placeholder(String name) {
        return "${" + name + "}";
    }
}
