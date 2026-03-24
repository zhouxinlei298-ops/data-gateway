package org.apollo.gateway.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 告警推送渠道枚举
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Getter
@AllArgsConstructor
public enum AlarmChannel {

    DINGTALK("DINGTALK", "钉钉"),
    WECHAT("WECHAT", "企业微信"),
    ;

    private final String code;
    private final String name;
}
