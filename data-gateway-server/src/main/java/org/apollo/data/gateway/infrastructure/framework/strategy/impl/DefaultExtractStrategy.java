package org.apollo.data.gateway.infrastructure.framework.strategy;

import lombok.extern.slf4j.Slf4j;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;

/**
 * 默认内容提取策略
 * 当没有匹配的策略时使用此兜底策略
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
public class DefaultExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType) {
        return msgType.toString();
    }

    @Override
    public String extractTitle(MsgType msgType) {
        return "告警通知";
    }

    @Override
    public boolean support(AlarmType alarmType, String msgType) {
        // 兜底策略，支持所有类型
        return true;
    }
}
