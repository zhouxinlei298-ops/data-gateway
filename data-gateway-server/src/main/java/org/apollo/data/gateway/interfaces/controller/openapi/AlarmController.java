package org.apollo.data.gateway.interfaces.controller.openapi;

import com.alibaba.fastjson.JSONObject;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.apollo.data.gateway.application.service.openapi.AlarmNotificationService;
import org.phoenix.annotation.response.Response;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * description: 告警通知管理
 *
 * @author zhouxinlei
 * @since 2022-11-09 14:18:04
 */
@Slf4j
@Response
@RestController
@RequestMapping("/openapi/alarm")
@Valid
@Api(tags = {"告警通知管理"})
@RequiredArgsConstructor
public class AlarmController {

    private final AlarmNotificationService alarmNotificationService;

    /**
     * 接收钉钉告警消息
     *
     * @param token     访问令牌
     * @param sign     签名
     * @param timestamp 时间戳
     * @param jsonObject 推送内容
     * @param request HTTP请求
     * @return boolean
     */
    @PostMapping("dingTalk")
    public boolean sendDingTalkNotice(@RequestParam("access_token") String token,
                                      @RequestParam("sign") String sign,
                                      @RequestParam("timestamp") String timestamp,
                                      @RequestBody JSONObject jsonObject,
                                      HttpServletRequest request) {
        DingTalkPushDTO dto = new DingTalkPushDTO();
        dto.setAccessToken(token);
        dto.setSign(sign);
        dto.setTimestamp(timestamp);
        dto.setContent(jsonObject);
        RequestLocalContextHolder.setName("robot");
        AlarmPushResultVO result = alarmNotificationService.sendDingTalk(dto, request);
        return result.getSuccess();
    }

    /**
     * 接收企业微信告警消息
     *
     * @param token     访问令牌
     * @param jsonObject 推送内容
     * @param request HTTP请求
     * @return boolean
     */
    @PostMapping("wechat")
    public boolean sendWechatNotice(@RequestParam("access_token") String token,
                                    @RequestBody JSONObject jsonObject,
                                    HttpServletRequest request) {
        WechatPushDTO dto = new WechatPushDTO();
        dto.setAccessToken(token);
        dto.setContent(jsonObject);
        RequestLocalContextHolder.setName("robot");
        AlarmPushResultVO result = alarmNotificationService.sendWechat(dto, request);
        return result.getSuccess();
    }
}
