package org.apollo.data.gateway.infrastructure.framework.utils;

import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.entity.MsgType;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategyFactory;
import org.springframework.stereotype.Component;

/**
 * 告警内容提取工具。
 * <p>
 * 基于phoenix-alarm框架，使用策略模式根据消息类型（文本、Markdown等）和渠道（钉钉、企业微信等）
 * 从告警消息对象中提取纯文本内容、标题和消息类型。
 * <p>
 * 支持两种输入形式：
 * <ul>
 *   <li>MsgType对象 - 从框架标准的消息类型中提取</li>
 *   <li>JSONObject - 兼容AlarmController的原始JSON参数</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AlarmContentExtractor {

    /**
     * 告警内容提取策略工厂，根据渠道和消息类型获取对应的提取策略
     */
    private final AlarmContentExtractStrategyFactory strategyFactory;

    /**
     * 从 MsgType 中提取纯文本
     *
     * @param msgType 消息类型对象
     * @return 纯文本内容
     */
    public String extractPlainText(MsgType msgType) {
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(msgType);
        return strategy.extractPlainText(msgType, null);
    }

    /**
     * 从 MsgType 中提取标题
     *
     * @param msgType 消息类型对象
     * @return 标题
     */
    public String extractTitle(MsgType msgType) {
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(msgType);
        return strategy.extractTitle(msgType, null);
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
    public String extractPlainText(AlarmChannel channel, JSONObject content) {
        String msgtype = content.getString("msgtype");

        // 获取对应策略，直接传递 content
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(channel, msgtype);
        return strategy.extractPlainText(null, content);
    }

    /**
     * 从 JSONObject 中提取标题（兼容 AlarmController 的 JSONObject 参数）
     *
     * @param channel 渠道（DINGTALK 或 WECHAT）
     * @param content JSON 内容
     * @return 标题
     */
    public String extractTitle(AlarmChannel channel, JSONObject content) {
        // 根据渠道确定 AlarmType
        String msgtype = content.getString("msgtype");

        // 获取对应策略，直接传递 content
        AlarmContentExtractStrategy strategy = strategyFactory.getStrategy(channel, msgtype);
        return strategy.extractTitle(null, content);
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
