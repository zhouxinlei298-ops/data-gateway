package org.apollo.data.gateway.interfaces.controller.openapi;

import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.util.NetworkUtil;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.AlarmNotificationService;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * description: 告警通知管理
 *
 * @author zhouxinlei
 * @since 2022-11-09 14:18:04
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/openapi/alarm")
@Valid
@Tag(name = "告警通知管理")
@RequiredArgsConstructor
public class AlarmController {

    private final AlarmNotificationService alarmNotificationService;

    /**
     * 接收钉钉告警消息
     *
     * @param token      访问令牌
     * @param sign       签名
     * @param timestamp  时间戳
     * @param jsonObject 推送内容
     * @param request    HTTP请求
     * @return Mono<Boolean>
     */
    @PostMapping("dingTalk")
    public Mono<Boolean> sendDingTalkNotice(@RequestParam("access_token") String token,
                                            @RequestParam("sign") String sign,
                                            @RequestParam("timestamp") String timestamp,
                                            @RequestBody JSONObject jsonObject,
                                            HttpServletRequest request) {
        DingTalkPushDTO dto = new DingTalkPushDTO();
        dto.setAccessToken(token);
        dto.setSign(sign);
        dto.setTimestamp(timestamp);
        dto.setContent(jsonObject);
        String requestIp = NetworkUtil.getIpAddress(request);
        return Mono.defer(() -> {
            RequestLocalContextHolder.setName("robot");
            return alarmNotificationService.sendDingTalk(dto, requestIp)
                    .map(AlarmPushResultVO::getSuccess);
        });
    }

    /**
     * 接收企业微信告警消息
     *
     * @param token      访问令牌
     * @param jsonObject 推送内容
     * @param request    HTTP请求
     * @return Mono<Boolean>
     */
    @PostMapping("wechat")
    public Mono<Boolean> sendWechatNotice(@RequestParam("access_token") String token,
                                          @RequestBody JSONObject jsonObject,
                                          HttpServletRequest request) {
        WechatPushDTO dto = new WechatPushDTO();
        dto.setAccessToken(token);
        dto.setContent(jsonObject);
        String requestIp = NetworkUtil.getIpAddress(request);
        return Mono.defer(() -> {
            RequestLocalContextHolder.setName("robot");
            return alarmNotificationService.sendWechat(dto, requestIp)
                    .map(AlarmPushResultVO::getSuccess);
        });
    }
}
