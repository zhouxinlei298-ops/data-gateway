package org.apollo.data.gateway.infrastructure.framework.strategy;

import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;

/**
 * 告警内容提取策略接口
 * 基于 phoenix-alarm 框架，针对不同渠道和消息类型提取内容
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public interface AlarmContentExtractStrategy {

    /**
     * 提取纯文本（用于搜索）
     *
     * @param msgType 消息类型对象
     * @return 纯文本内容
     */
    String extractPlainText(MsgType msgType);

    /**
     * 提取标题
     *
     * @param msgType 消息类型对象
     * @return 标题
     */
    String extractTitle(MsgType msgType);

    /**
     * 判断是否支持该告警类型和消息类型组合
     *
     * @param alarmType 告警类型（DINGTALK/WETALK）
     * @param msgType  消息类型（text/markdown/link等）
     * @return 是否支持
     */
    boolean support(AlarmType alarmType, String msgType);
}
