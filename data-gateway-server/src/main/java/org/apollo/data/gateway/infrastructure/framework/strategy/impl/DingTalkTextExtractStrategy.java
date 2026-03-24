package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.phoenix.alarm.entity.dingtalk.DingTalkText;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

/**
 * 钉钉文本消息提取策略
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
        if (msgType instanceof DingTalkText) {
            DingTalkText textMsg = (DingTalkText) msgType;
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
    public boolean support(AlarmType alarmType, String msgType) {
        return AlarmType.DINGTALK.equals(alarmType) && "text".equals(msgType);
    }
}
