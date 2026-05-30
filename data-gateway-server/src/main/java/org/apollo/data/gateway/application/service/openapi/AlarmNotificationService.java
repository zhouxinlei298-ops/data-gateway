package org.apollo.data.gateway.application.service.openapi;

import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import reactor.core.publisher.Mono;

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
     * @param dto       钉钉推送DTO
     * @param requestIp 客户端IP
     * @return 推送结果
     */
    Mono<AlarmPushResultVO> sendDingTalk(DingTalkPushDTO dto, String requestIp);

    /**
     * 发送企业微信通知
     *
     * @param dto       企业微信推送DTO
     * @param requestIp 客户端IP
     * @return 推送结果
     */
    Mono<AlarmPushResultVO> sendWechat(WechatPushDTO dto, String requestIp);
}
