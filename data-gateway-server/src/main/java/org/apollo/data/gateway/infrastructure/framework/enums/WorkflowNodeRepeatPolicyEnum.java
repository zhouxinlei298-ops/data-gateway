package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流可重复节点记录策略枚举。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Getter
@AllArgsConstructor
public enum WorkflowNodeRepeatPolicyEnum {

    UPSERT("UPSERT", "同记录覆盖"),
    REJECT_DUPLICATE("REJECT_DUPLICATE", "拒绝重复"),
    APPEND_VERSION("APPEND_VERSION", "追加版本"),
    ;

    private final String code;
    private final String desc;

    public static WorkflowNodeRepeatPolicyEnum defaultPolicy() {
        return UPSERT;
    }

    public static boolean contains(String code) {
        return fromCode(code) != null;
    }

    public static WorkflowNodeRepeatPolicyEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (WorkflowNodeRepeatPolicyEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
