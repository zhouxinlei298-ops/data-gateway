package org.apollo.gateway.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 告警推送状态枚举
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Getter
@AllArgsConstructor
public enum AlarmPushStatus {

    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String name;

    /**
     * 根据状态码获取状态名称
     *
     * @param code 状态码
     * @return 状态名称，如果未找到则返回空字符串
     */
    public static String getNameByCode(String code) {
        for (AlarmPushStatus status : values()) {
            if (status.code.equals(code)) {
                return status.name;
            }
        }
        return "";
    }
}
