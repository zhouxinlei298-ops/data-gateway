package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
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
    public String extractPlainText(MsgType msgType) {
        if (msgType instanceof DingTalkText) {
            DingTalkText textMsg = (DingTalkText) msgType;
            DingTalkText.Text text = textMsg.getText();
            return text != null ? text.getContent() : "";
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType) {
        if (msgType instanceof DingTalkText) {
            DingTalkText textMsg = (DingTalkText) msgType;
            DingTalkText.Text text = textMsg.getText();
            String content = text != null ? text.getContent() : "";
            // 截取前50个字符作为标题
            return StrUtil.length(content) > 50
                ? StrUtil.sub(content, 0, 50) + "..."
                : content;
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmType alarmType, String msgType) {
        return AlarmType.DINGTALK.equals(alarmType) && "text".equals(msgType);
    }
}
