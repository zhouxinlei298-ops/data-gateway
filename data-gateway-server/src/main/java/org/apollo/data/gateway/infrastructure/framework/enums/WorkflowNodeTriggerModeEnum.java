package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流节点触发模式枚举。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Getter
@AllArgsConstructor
public enum WorkflowNodeTriggerModeEnum {

    ONCE("ONCE", "单记录"),
    REPEATABLE("REPEATABLE", "可重复记录"),
    ;

    private final String code;
    private final String desc;

    public static WorkflowNodeTriggerModeEnum defaultMode() {
        return ONCE;
    }

    public static boolean contains(String code) {
        return fromCode(code) != null;
    }

    public static WorkflowNodeTriggerModeEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (WorkflowNodeTriggerModeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
