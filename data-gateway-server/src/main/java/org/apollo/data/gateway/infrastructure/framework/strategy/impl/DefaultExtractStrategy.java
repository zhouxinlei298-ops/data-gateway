package org.apollo.data.gateway.infrastructure.framework.strategy.impl;

import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.extern.slf4j.Slf4j;
import com.github.sparkzxl.alarm.entity.MsgType;
import org.apollo.data.gateway.infrastructure.framework.strategy.AlarmContentExtractStrategy;

/**
 * 默认内容提取策略
 * 当没有匹配的策略时使用此兜底策略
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
