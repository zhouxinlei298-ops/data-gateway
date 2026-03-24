package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.phoenix.alarm.entity.dingtalk.DingTalkMarkDown;
import org.phoenix.alarm.entity.MsgType;
import org.phoenix.alarm.enums.AlarmType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;
import org.springframework.stereotype.Component;

/**
 * 钉钉 Markdown 消息提取策略
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Component
public class DingTalkMarkdownExtractStrategy implements AlarmContentExtractStrategy {

    @Override
    public String extractPlainText(MsgType msgType) {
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
    public String extractTitle(MsgType msgType) {
        if (msgType instanceof DingTalkMarkDown) {
            DingTalkMarkDown mdMsg = (DingTalkMarkDown) msgType;
            DingTalkMarkDown.MarkDown markdown = mdMsg.getMarkdown();
            return markdown != null ? markdown.getTitle() : "";
        }
        return "告警通知";
    }

    @Override
    public boolean support(AlarmType alarmType, String msgType) {
        return AlarmType.DINGTALK.equals(alarmType) && "markdown".equals(msgType);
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
