package org.apollo.data.gateway.infrastructure.framework.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * description: 数据来源定义字段用途
 *
 * @author zhouxinlei
 * @since 2025-06-06 09:21:50
 */
@Getter
@AllArgsConstructor
public enum RequestSchemaDatasourceEnum {

    ENVIRONMENT_VARIABLE("environment_variable", "应用环境变量"),
    TRANSFORM_TASK("transform_task", "转换任务字段"),
    REQUEST_PARAM("request_param", "请求参数"),
    ;

    private final String code;
    private final String message;

    public static RequestSchemaDatasourceEnum get(String code) {
        for (RequestSchemaDatasourceEnum value : values()) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }

}
