package org.apollo.data.gateway.infrastructure.framework.util;

import com.alibaba.fastjson.JSONObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.entity.dingtalk.DingTalkMsgType;
import org.phoenix.alarm.entity.wechat.WeTalkMsgType;
import org.phoenix.alarm.enums.AlarmType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategyFactory;
import org.springframework.stereotype.Component;

/**
 * 告警内容提取工具
 * 基于 phoenix-alarm 框架，使用策略模式提取内容
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmContentExtractor {

    private final AlarmContentExtractStrategyFactory strategyFactory;

    /**
     * 从 MsgType 中提取纯文本
     *
     * @param msgType 消息类型对象
     * @return 纯文本内容
     */
    public String extractPlainText(MsgType msgType) {
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(msgType);
        return strategy.extractPlainText(msgType);
    }

    /**
     * 从 MsgType 中提取标题
     *
     * @param msgType 消息类型对象
     * @return 标题
     */
    public String extractTitle(MsgType msgType) {
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(msgType);
        return strategy.extractTitle(msgType);
    }

    /**
     * 从 MsgType 中获取消息类型
     *
     * @param msgType 消息类型对象
     * @return 消息类型字符串
     */
    public String getMsgType(MsgType msgType) {
        return msgType.getMsgtype();
    }

    /**
     * 从 JSONObject 中提取纯文本（兼容 AlarmController 的 JSONObject 参数）
     *
     * @param channel 渠道（DINGTALK 或 WECHAT）
     * @param content JSON 内容
     * @return 纯文本内容
     */
    public String extractPlainText(String channel, JSONObject content) {
        // 根据渠道确定 AlarmType
        AlarmType alarmType = "DINGTALK".equals(channel) ? AlarmType.DINGTALK : AlarmType.WETALK;
        String msgtype = content.getString("msgtype");

        // 创建临时 MsgType 用于策略匹配
        MsgType tempMsgType = new MsgType();
        tempMsgType.setAlarmType(alarmType);
        tempMsgType.setMsgtype(msgtype);

        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(tempMsgType);
        return strategy.extractPlainText(tempMsgType);
    }

    /**
     * 从 JSONObject 中提取标题（兼容 AlarmController 的 JSONObject 参数）
     *
     * @param channel 渠道（DINGTALK 或 WECHAT）
     * @param content JSON 内容
     * @return 标题
     */
    public String extractTitle(String channel, JSONObject content) {
        // 根据渠道确定 AlarmType
        AlarmType alarmType = "DINGTALK".equals(channel) ? AlarmType.DINGTALK : AlarmType.WETALK;
        String msgtype = content.getString("msgtype");

        // 创建临时 MsgType 用于策略匹配
        MsgType tempMsgType = new MsgType();
        tempMsgType.setAlarmType(alarmType);
        tempMsgType.setMsgtype(msgtype);

        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(tempMsgType);
        return strategy.extractTitle(tempMsgType);
    }

    /**
     * 从 JSONObject 中获取消息类型
     *
     * @param content JSON 内容
     * @return 消息类型字符串
     */
    public String getMsgType(JSONObject content) {
        return content != null ? content.getString("msgtype") : "unknown";
    }
}
