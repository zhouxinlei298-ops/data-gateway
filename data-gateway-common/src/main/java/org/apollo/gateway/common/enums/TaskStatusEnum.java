package org.apollo.gateway.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 任务状态
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-29 13:52
 */
@Getter
@AllArgsConstructor
public enum TaskStatusEnum {

    /**
     * 任务状态
     */
    IN_HAND(1, "待处理"),
    HANDING(2, "处理中"),
    SUCCESS(3, "成功"),
    FAILED(4, "失败"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;

    private final String desc;

    public static String getValue(int code) {
        for (TaskStatusEnum ele : values()) {
            if (ele.getCode() == code) {
                return ele.getDesc();
            }
        }
        return null;
    }

    public static TaskStatusEnum get(int code) {
        for (TaskStatusEnum ele : values()) {
            if (ele.getCode() == code) {
                return ele;
            }
        }
        return null;
    }
}
