package org.apollo.data.gateway.infrastructure.framework.strategy;

import lombok.RequiredArgsConstructor;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 告警内容提取策略工厂
 * 根据消息类型自动选择对应的提取策略
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Component
@RequiredArgsConstructor
public class AlarmContentExtractStrategyFactory {

    /**
     * 所有策略实现会自动注入到这个列表
     */
    private final List<AlarmContentExtractStrategy> strategies;

    /**
     * 根据 MsgType 获取对应的策略
     *
     * @param msgType 消息类型对象
     * @return 提取策略，如果没有匹配的则返回默认策略
     */
    public AlarmContentExtractStrategy getStrategy(MsgType msgType) {
        return strategies.stream()
            .filter(strategy -> strategy.support(msgType.getAlarmType(), msgType.getMsgtype()))
            .findFirst()
            .orElse(new org.apollo.data.gateway.infrastructure.framework.strategy.impl.DefaultExtractStrategy());
    }

    /**
     * 根据 AlarmType 和 msgtype 获取对应的策略
     *
     * @param alarmType 告警类型
     * @param msgtype  消息类型（text/markdown/link等）
     * @return 提取策略，如果没有匹配的则返回默认策略
     */
    public AlarmContentExtractStrategy getStrategy(AlarmType alarmType, String msgtype) {
        return strategies.stream()
            .filter(strategy -> strategy.support(alarmType, msgtype))
            .findFirst()
            .orElse(new org.apollo.data.gateway.infrastructure.framework.strategy.impl.DefaultExtractStrategy());
    }
}
