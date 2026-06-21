package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.entity.MsgType;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import com.github.sparkzxl.alarm.wetalk.entity.WeText;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 企业微信文本消息提取策略
 * <p>
 * 针对企业微信（WETALK）text 类型消息提取纯文本和标题。
 * 支持从 {@link WeText} 对象或 {@link JSONObject} 两种数据源提取内容，
 * 处理 @ 提醒列表和手机号提醒，标题截取前50个字符。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class WechatTextExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("text")) {
            return extractPlainTextFromJson(content);
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof WeText textMsg) {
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
    public String extractTitle(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("text")) {
            return extractTitleFromJson(content);
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof WeText textMsg) {
            WeText.Text text = textMsg.getText();
            String textContent = text != null ? text.getContent() : "";
            // 截取前50个字符作为标题
            return StrUtil.length(textContent) > 50
                    ? StrUtil.sub(textContent, 0, 50) + "..."
                    : textContent;
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmChannel channel, String msgType) {
        return AlarmChannel.WETALK.equals(channel) && "text".equals(msgType);
    }

    /**
     * 从 JSONObject 提取纯文本
     */
    private String extractPlainTextFromJson(JSONObject content) {
        JSONObject text = content.getJSONObject("text");
        if (text == null) {
            return "";
        }

        StringBuilder plainText = new StringBuilder(text.getString("content"));

        // 处理 @ 提醒列表
        List<String> mentionedList = text.getJSONArray("mentioned_list") == null ? null
                : text.getJSONArray("mentioned_list").toJavaList(String.class);
        if (mentionedList != null && !mentionedList.isEmpty()) {
            String mentions = mentionedList.stream()
                    .map(user -> "@" + user)
                    .collect(Collectors.joining(" "));
            plainText.append(" ").append(mentions);
        }

        // 处理手机号 @ 提醒
        List<String> mentionedMobileList = text.getJSONArray("mentioned_mobile_list") == null ? null
                : text.getJSONArray("mentioned_mobile_list").toJavaList(String.class);
        if (mentionedMobileList != null && !mentionedMobileList.isEmpty()) {
            String mentions = mentionedMobileList.stream()
                    .map(phone -> "@" + phone)
                    .collect(Collectors.joining(" "));
            plainText.append(" ").append(mentions);
        }

        return plainText.toString();
    }

    /**
     * 从 JSONObject 提取标题
     */
    private String extractTitleFromJson(JSONObject content) {
        JSONObject text = content.getJSONObject("text");
        String textContent = text != null ? text.getString("content") : "";
        // 截取前50个字符作为标题
        return StrUtil.length(textContent) > 50
                ? StrUtil.sub(textContent, 0, 50) + "..."
                : textContent;
    }
}
