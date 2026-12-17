package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * <p>
 * JSON 配置导入方式。
 * </p>
 *
 * <p>任务（task）、接口（api）、模型（model）等导入链路共用；应用（application）
 * 链路额外支持链路内常量 {@code COVER}，不纳入本枚举。</p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@AllArgsConstructor
public enum ImportModeEnum {

    /**
     * 全量覆盖导入：清空既有数据后整体导入。
     */
    FULL_COVER("FULL_COVER", "全量覆盖导入"),

    /**
     * 增量覆盖导入：仅覆盖导入文件中命中的数据。
     */
    UPDATE_COVER("UPDATE_COVER", "增量覆盖导入");

    private final String code;
    private final String message;

    /**
     * 按导入方式编码查找导入模式。
     *
     * @param code 导入方式编码
     * @return 匹配的导入模式；编码为空或不存在的返回 null
     */
    public static ImportModeEnum get(String code) {
        for (ImportModeEnum value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
