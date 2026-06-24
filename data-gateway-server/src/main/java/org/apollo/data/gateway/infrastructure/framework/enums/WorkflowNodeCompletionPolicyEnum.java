package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流节点完成策略枚举。
 *
 * @author zhouxinlei
 * @since 2026-06-24
 */
@Getter
@AllArgsConstructor
public enum WorkflowNodeCompletionPolicyEnum {

    FIRST_SUCCESS("FIRST_SUCCESS", "任一成功"),
    ALL_SUCCESS("ALL_SUCCESS", "全部成功"),
    COUNT_REACHED("COUNT_REACHED", "达到数量"),
    MANUAL("MANUAL", "人工完成"),
    ;

    private final String code;
    private final String desc;

    public static WorkflowNodeCompletionPolicyEnum defaultPolicy() {
        return FIRST_SUCCESS;
    }

    public static boolean contains(String code) {
        return fromCode(code) != null;
    }

    public static WorkflowNodeCompletionPolicyEnum fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (WorkflowNodeCompletionPolicyEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
