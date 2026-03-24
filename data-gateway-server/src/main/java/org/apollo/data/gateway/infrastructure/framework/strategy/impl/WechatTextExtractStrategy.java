package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.phoenix.alarm.entity.wechat.WeText;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 企业微信文本消息提取策略
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class WechatTextExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType) {
        if (msgType instanceof WeText) {
            WeText textMsg = (WeText) msgType;
            WeText.Text text = textMsg.getText();
            if (text == null) {
                return "";
            }

            StringBuilder plainText = new StringBuilder(text.getContent());

            // 处理 @ 提醒列表
            List<String> mentionedList = text.getMentioned_list();
            if (mentionedList != null && !mentionedList.isEmpty()) {
                String mentions = mentionedList.stream()
                    .map(user -> "@" + user)
                    .collect(Collectors.joining(" "));
                plainText.append(" ").append(mentions);
            }

            // 处理手机号 @ 提醒
            List<String> mentionedMobileList = text.getMentioned_mobile_list();
            if (mentionedMobileList != null && !mentionedMobileList.isEmpty()) {
                String mentions = mentionedMobileList.stream()
                    .map(phone -> "@" + phone)
                    .collect(Collectors.joining(" "));
                plainText.append(" ").append(mentions);
            }

            return plainText.toString();
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType) {
        if (msgType instanceof WeText) {
            WeText textMsg = (WeText) msgType;
            WeText.Text text = textMsg.getText();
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
        return AlarmType.WETALK.equals(alarmType) && "text".equals(msgType);
    }
}
