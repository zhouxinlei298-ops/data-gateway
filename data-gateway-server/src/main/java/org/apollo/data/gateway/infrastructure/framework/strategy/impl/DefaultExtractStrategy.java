package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.entity.MsgType;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;

/**
 * 默认告警内容提取策略（兜底策略）
 * <p>
 * 当没有匹配到特定渠道和消息类型的提取策略时，使用此兜底策略。
 * 纯文本提取直接将 JSON 或 MsgType 序列化为字符串；标题提取使用固定的 "告警通知" 前缀。
 * {@link #support} 始终返回 true，确保作为最后的回退。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
public class DefaultExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null) {
            return content.toJSONString();
        }
        // 兼容从 MsgType 提取
        return msgType != null ? msgType.toString() : "";
    }

    @Override
    public String extractTitle(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null) {
            String msgtype = content.getString("msgtype");
            return "告警通知-" + msgtype;
        }
        // 兼容从 MsgType 提取
        return "告警通知";
    }

    @Override
    public boolean support(AlarmChannel channel, String msgType) {
        // 兜底策略，支持所有类型
        return true;
    }
}
