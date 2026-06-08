package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.dingtalk.entity.DingTalkText;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.extern.slf4j.Slf4j;
import com.github.sparkzxl.alarm.entity.MsgType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

/**
 * 钉钉文本消息提取策略
 * <p>
 * 针对钉钉（DINGTALK）text 类型消息提取纯文本和标题。
 * 支持从 {@link DingTalkText} 对象或 {@link JSONObject} 两种数据源提取内容，
 * 标题截取前50个字符。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class DingTalkTextExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("text")) {
            JSONObject text = content.getJSONObject("text");
            return text != null ? text.getString("content") : "";
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof DingTalkText textMsg) {
            DingTalkText.Text text = textMsg.getText();
            return text != null ? text.getContent() : "";
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("text")) {
            JSONObject text = content.getJSONObject("text");
            String textContent = text != null ? text.getString("content") : "";
            return StrUtil.length(textContent) > 50
                ? StrUtil.sub(textContent, 0, 50) + "..."
                : textContent;
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof DingTalkText) {
            DingTalkText textMsg = (DingTalkText) msgType;
            DingTalkText.Text text = textMsg.getText();
            String textContent = text != null ? text.getContent() : "";
            return StrUtil.length(textContent) > 50
                ? StrUtil.sub(textContent, 0, 50) + "..."
                : textContent;
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmChannel channel, String msgType) {
        return AlarmChannel.DINGTALK.equals(channel) && "text".equals(msgType);
    }
}
