package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.net.url.UrlBuilder;
import com.alibaba.fastjson.JSONObject;
import com.github.sparkzxl.alarm.enums.AlarmChannel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.openapi.AlarmNotificationService;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.apollo.gateway.common.constant.AppConstant;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * 告警推送服务实现
 * 封装钉钉和企业微信的推送逻辑
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmNotificationServiceImpl implements AlarmNotificationService {

    private final WebClient webClient;

    private static final String EMPTY_CONTENT_ERROR = "告警推送内容不能为空";

    @Override
    public Mono<AlarmPushResultVO> sendDingTalk(DingTalkPushDTO dto, String requestIp) {
        return Mono.defer(() -> {
            long startTime = System.currentTimeMillis();

            UrlBuilder urlBuilder = UrlBuilder.of(AlarmChannel.DINGTALK.getRobotUrl() + dto.getAccessToken());
            urlBuilder.addQuery(AppConstant.SIGN, dto.getSign());
            urlBuilder.addQuery(AppConstant.TIMESTAMP, dto.getTimestamp());

            return doSend(AlarmChannel.DINGTALK, dto.getContent(), urlBuilder.toString(), startTime);
        });
    }

    @Override
    public Mono<AlarmPushResultVO> sendWechat(WechatPushDTO dto, String requestIp) {
        return Mono.defer(() -> {
            long startTime = System.currentTimeMillis();
            String requestUrl = AlarmChannel.WETALK.getRobotUrl() + dto.getAccessToken();

            return doSend(AlarmChannel.WETALK, dto.getContent(), requestUrl, startTime);
        });
    }

    /**
     * 统一的推送处理逻辑
     */
    private Mono<AlarmPushResultVO> doSend(AlarmChannel channel, JSONObject content, String requestUrl, long startTime) {
        if (content == null) {
            return Mono.just(completeWithValidationError(startTime, EMPTY_CONTENT_ERROR));
        }

        return webClient.post()
                .uri(requestUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(content.toJSONString())
                .exchangeToMono(response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .map(body -> completeWithBody(channel, response.statusCode(), startTime, body)))
                .onErrorResume(e -> Mono.just(completeWithError(channel, startTime, e)));
    }

    private AlarmPushResultVO completeWithBody(AlarmChannel channel,
                                               HttpStatusCode statusCode,
                                               long startTime,
                                               String body) {
        long consumingTime = System.currentTimeMillis() - startTime;

        if (!statusCode.is2xxSuccessful()) {
            String errorCode = "HTTP_" + statusCode.value();
            log.warn("{} send message call failed with HTTP status {}, resp:{}",
                    channel.getType(), statusCode.value(), body);
            return toResult(false, errorCode, consumingTime);
        }

        try {
            JSONObject result = JSONObject.parseObject(body);
            Integer errcode = result.getInteger("errcode");
            if (Integer.valueOf(0).equals(errcode)) {
                if (log.isDebugEnabled()) {
                    log.debug("{} send message call success, resp:{}", channel.getType(), body);
                }
                return toResult(true, null, consumingTime);
            }

            return toResult(false, result.getString("errmsg"), consumingTime);
        } catch (Exception e) {
            log.error("{} send response parse error", channel.getType(), e);
            return toResult(false, e.getMessage(), consumingTime);
        }
    }

    private AlarmPushResultVO completeWithValidationError(long startTime,
                                                          String errorMessage) {
        return toResult(false, errorMessage, System.currentTimeMillis() - startTime);
    }

    private AlarmPushResultVO completeWithError(AlarmChannel channel,
                                                long startTime,
                                                Throwable e) {
        log.error("{} send error", channel.getType(), e);
        return toResult(false, e.getMessage(), System.currentTimeMillis() - startTime);
    }

    private AlarmPushResultVO toResult(boolean success, String errorMessage, long consumingTime) {
        AlarmPushResultVO resultVO = new AlarmPushResultVO();
        resultVO.setSuccess(success);
        resultVO.setErrorMessage(errorMessage);
        resultVO.setConsumingTime(consumingTime);
        return resultVO;
    }
}
