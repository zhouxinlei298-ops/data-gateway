package org.apollo.data.gateway.infrastructure.framework.strategy;

import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.entity.MsgType;
import com.github.sparkzxl.alarm.enums.AlarmChannel;

/**
 * 告警内容提取策略接口
 * <p>
 * 基于 phoenix-alarm 框架，针对不同告警渠道（钉钉/企业微信）和消息类型（text/markdown）提取内容。
 * 每种渠道+消息类型组合对应一个实现，由 {@link AlarmContentExtractStrategyFactory} 统一分发。
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public interface AlarmContentExtractStrategy {

    /**
     * 提取纯文本（用于搜索）
     * 优先从 JSONObject 提取，如果 content 为空则从 MsgType 提取
     *
     * @param msgType 消息类型对象（可能为 null）
     * @param content JSON 内容（优先使用）
     * @return 纯文本内容
     */
    String extractPlainText(MsgType msgType, JSONObject content);

    /**
     * 提取标题
     * 优先从 JSONObject 提取，如果 content 为空则从 MsgType 提取
     *
     * @param msgType 消息类型对象（可能为 null）
     * @param content JSON 内容（优先使用）
     * @return 标题
     */
    String extractTitle(MsgType msgType, JSONObject content);

    /**
     * 判断是否支持该告警类型和消息类型组合
     *
     * @param channel 告警类型（DINGTALK/WETALK）
     * @param msgType  消息类型（text/markdown/link等）
     * @return 是否支持
     */
    boolean support(AlarmChannel channel, String msgType);
}
