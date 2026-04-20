package org.apollo.data.gateway.application.service.openapi;

import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 告警推送服务接口
 * 封装钉钉和企业微信的推送逻辑
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public interface AlarmNotificationService {

    /**
     * 发送钉钉通知
     *
     * @param dto 钉钉推送DTO
     * @param request HTTP请求（用于获取客户端IP）
     * @return 推送结果
     */
    AlarmPushResultVO sendDingTalk(DingTalkPushDTO dto, HttpServletRequest request);

    /**
     * 发送企业微信通知
     *
     * @param dto 企业微信推送DTO
     * @param request HTTP请求（用于获取客户端IP）
     * @return 推送结果
     */
    AlarmPushResultVO sendWechat(WechatPushDTO dto, HttpServletRequest request);
}
