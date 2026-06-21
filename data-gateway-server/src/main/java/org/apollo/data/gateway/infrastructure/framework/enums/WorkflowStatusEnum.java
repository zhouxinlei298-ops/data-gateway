package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 工作流实例与节点实例状态枚举。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Getter
@AllArgsConstructor
public enum WorkflowStatusEnum {

    CREATING("CREATING", "创建中"),
    WAITING("WAITING", "等待中"),
    READY("READY", "就绪"),
    RUNNING("RUNNING", "运行中"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败"),
    SKIPPED("SKIPPED", "已跳过"),
    CANCELED("CANCELED", "已取消"),
    ;

    private final String code;
    private final String desc;

    public static String getDesc(String code) {
        if (code == null) {
            return null;
        }
        for (WorkflowStatusEnum value : values()) {
            if (value.code.equals(code)) {
                return value.getDesc();
            }
        }
        return code;
    }

}
