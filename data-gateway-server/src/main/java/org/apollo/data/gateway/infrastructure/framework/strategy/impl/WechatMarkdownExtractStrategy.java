package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.entity.wechat.WeMarkdown;
import org.phoenix.alarm.enums.AlarmType;
import org.springframework.stereotype.Component;

/**
 * 企业微信 Markdown 消息提取策略
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class WechatMarkdownExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType) {
        if (msgType instanceof WeMarkdown) {
            WeMarkdown mdMsg = (WeMarkdown) msgType;
            WeMarkdown.Markdown markdown = mdMsg.getMarkdown();
            if (markdown == null) {
                return "";
            }

            // 企业微信的 markdown 只有 content 字段
            String content = markdown.getContent();
            return removeMarkdownSyntax(content);
        }
        return "";
    }

    @Override
    public String extractTitle(MsgType msgType) {
        if (msgType instanceof WeMarkdown) {
            WeMarkdown mdMsg = (WeMarkdown) msgType;
            WeMarkdown.Markdown markdown = mdMsg.getMarkdown();
            if (markdown != null && StrUtil.isNotBlank(markdown.getContent())) {
                // 从第一行提取标题（去掉 # 标记）
                String content = markdown.getContent();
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
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmType alarmType, String msgType) {
        return AlarmType.WETALK.equals(alarmType) && "markdown".equals(msgType);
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
