package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.dingtalk.entity.DingTalkMarkDown;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.extern.slf4j.Slf4j;
import com.github.sparkzxl.alarm.entity.MsgType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

/**
 * 钉钉 Markdown 消息提取策略
 * <p>
 * 针对钉钉（DINGTALK）markdown 类型消息提取纯文本和标题。
 * 支持从 {@link DingTalkMarkDown} 对象或 {@link JSONObject} 两种数据源提取内容，
 * 纯文本提取时会移除 Markdown 语法标记（标题、粗体、斜体、链接、代码块等）。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class DingTalkMarkdownExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("markdown")) {
            JSONObject markdown = content.getJSONObject("markdown");
            if (markdown != null) {
                StringBuilder plainText = new StringBuilder();
                String title = markdown.getString("title");
                if (StrUtil.isNotBlank(title)) {
                    plainText.append(title).append(" ");
                }
                plainText.append(removeMarkdownSyntax(markdown.getString("text")));
                return plainText.toString();
            }
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof DingTalkMarkDown) {
            DingTalkMarkDown mdMsg = (DingTalkMarkDown) msgType;
            DingTalkMarkDown.MarkDown markdown = mdMsg.getMarkdown();
            if (markdown == null) {
                return "";
            }

            StringBuilder plainText = new StringBuilder();
            if (StrUtil.isNotBlank(markdown.getTitle())) {
                plainText.append(markdown.getTitle()).append(" ");
            }
            plainText.append(removeMarkdownSyntax(markdown.getText()));
            return plainText.toString();
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("markdown")) {
            JSONObject markdown = content.getJSONObject("markdown");
            return markdown != null ? markdown.getString("title") : "";
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof DingTalkMarkDown) {
            DingTalkMarkDown mdMsg = (DingTalkMarkDown) msgType;
            DingTalkMarkDown.MarkDown markdown = mdMsg.getMarkdown();
            return markdown != null ? markdown.getTitle() : "";
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmChannel channel, String msgType) {
        return AlarmChannel.DINGTALK.equals(channel) && "markdown".equals(msgType);
    }

    /**
     * 移除 Markdown 语法标记
     */
    private String removeMarkdownSyntax(String markdown) {
        if (StrUtil.isBlank(markdown)) {
            return "";
        }
        return markdown
                // 移除标题标记
                .replaceAll("#+\\s*", "")
                // 移除粗体
                .replaceAll("\\*\\*([^*]+)\\*\\*", "$1")
                // 移除斜体
                .replaceAll("\\*([^*]+)\\*", "$1")
                // 移除图片
                .replaceAll("!\\[[^\\]]*\\]\\([^)]+\\)", "")
                // 移除链接
                .replaceAll("\\[[^\\]]*\\]\\([^)]+\\)", "")
                // 移除代码块
                .replaceAll("```[\\s\\S]*?```", "")
                // 移除行内代码
                .replaceAll("`([^`]+)`", "$1")
                .trim();
    }
}
