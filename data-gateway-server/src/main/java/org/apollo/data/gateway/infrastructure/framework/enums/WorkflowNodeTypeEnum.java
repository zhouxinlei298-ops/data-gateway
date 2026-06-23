package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流任务节点类型枚举。
 *
 * @author zhouxinlei
 * @since 2026-06-23
 */
@Getter
@AllArgsConstructor
public enum WorkflowNodeTypeEnum {

    START("START", "开始"),
    TASK("TASK", "任务"),
    GATEWAY("GATEWAY", "网关"),
    END("END", "结束"),
    ;

    private final String code;
    private final String desc;

    public static boolean contains(String code) {
        if (code == null) {
            return false;
        }
        for (WorkflowNodeTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return true;
            }
        }
        return false;
    }

    public static String getDesc(String code) {
        if (code == null) {
            return null;
        }
        for (WorkflowNodeTypeEnum value : values()) {
            if (value.code.equals(code)) {
                return value.getDesc();
            }
        }
        return code;
    }

}
