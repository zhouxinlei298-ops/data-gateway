package org.apollo.data.gateway.infrastructure.framework.mapping;

import java.util.Set;

/**
 * <p>
 * 映射规则配置字段规格。
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-06-14 11:08:15
 */
public record RuleConfigSpec(String ruleType,
                             String subtype,
                             Set<String> allowedFields,
                             Set<String> requiredFields) {

    public static String key(String ruleType, String subtype) {
        return ruleType + ":" + subtype;
    }

    public String key() {
        return key(ruleType, subtype);
    }
}
