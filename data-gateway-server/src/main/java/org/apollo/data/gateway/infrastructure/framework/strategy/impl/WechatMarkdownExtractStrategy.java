package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import com.github.sparkzxl.alarm.wetalk.entity.WeMarkdown;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import com.github.sparkzxl.alarm.entity.MsgType;
import org.springframework.stereotype.Component;

/**
 * 企业微信 Markdown 消息提取策略
 * <p>
 * 针对企业微信（WETALK）markdown 类型消息提取纯文本和标题。
 * 支持从 {@link WeMarkdown} 对象或 {@link JSONObject} 两种数据源提取内容，
 * 纯文本提取时会移除 Markdown 语法标记（标题、粗体、斜体、链接、代码块、引用、列表等），
 * 标题提取优先取首个 Markdown 标题行，否则截取前50个字符。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class WechatMarkdownExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("markdown")) {
            JSONObject markdown = content.getJSONObject("markdown");
            if (markdown != null) {
                String text = markdown.getString("content");
                return removeMarkdownSyntax(text);
            }
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof WeMarkdown mdMsg) {
            WeMarkdown.Markdown markdown = mdMsg.getMarkdown();
            if (markdown != null) {
                return removeMarkdownSyntax(markdown.getContent());
            }
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType, JSONObject content) {
        // 优先从 JSONObject 提取
        if (content != null && content.containsKey("markdown")) {
            JSONObject markdown = content.getJSONObject("markdown");
            if (markdown != null) {
                String text = markdown.getString("content");
                return extractTitleFromContent(text);
            }
        }
        // 兼容从 MsgType 提取
        if (msgType instanceof WeMarkdown mdMsg) {
            WeMarkdown.Markdown markdown = mdMsg.getMarkdown();
            if (markdown != null && StrUtil.isNotBlank(markdown.getContent())) {
                return extractTitleFromContent(markdown.getContent());
            }
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmChannel channel, String msgType) {
        return AlarmChannel.WETALK.equals(channel) && "markdown".equals(msgType);
    }

    /**
     * 从内容中提取标题
     */
    private String extractTitleFromContent(String content) {
        if (StrUtil.isBlank(content)) {
            return "";
        }
        String[] lines = content.split("\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (StrUtil.isNotBlank(trimmed)) {
                if (trimmed.startsWith("#")) {
                    return trimmed.replaceAll("#+\\s*", "").trim();
                }
                // 如果第一行不是标题，截取前50个字符
                return StrUtil.length(trimmed) > 50
                        ? StrUtil.sub(trimmed, 0, 50) + "..."
                        : trimmed;
            }
        }
        return StrUtil.length(content) > 50
                ? StrUtil.sub(content, 0, 50) + "..."
                : content;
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
                // 保留链接文本，移除链接URL
                .replaceAll("\\[[^\\]]*\\]\\([^)]+\\)", "$1")
                // 移除代码块
                .replaceAll("```[\\s\\S]*?```", "")
                // 移除行内代码
                .replaceAll("`([^`]+)`", "$1")
                // 移除引用
                .replaceAll(">\\s*", "")
                // 移除列表标记
                .replaceAll("-\\s+", "")
                // 换行替换为空格
                .replaceAll("\\n+", " ")
                .trim();
    }
}
