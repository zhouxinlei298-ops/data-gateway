package org.apollo.gateway.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 任务类型
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-01-29 13:52
 */
@Getter
@AllArgsConstructor
public enum TaskTypeEnum {

    /**
     * 任务状态
     */
    START_TASK(1, "开始任务"),
    NORMAL_TASK(2, "普通任务"),
    END_TASK(3, "结束任务"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;

    private final String desc;

    public static String getValue(int code) {
        for (TaskTypeEnum ele : values()) {
            if (ele.getCode() == code) {
                return ele.getDesc();
            }
        }
        return null;
    }

    public static TaskTypeEnum get(int code) {
        for (TaskTypeEnum ele : values()) {
            if (ele.getCode() == code) {
                return ele;
            }
        }
        return null;
    }
}
