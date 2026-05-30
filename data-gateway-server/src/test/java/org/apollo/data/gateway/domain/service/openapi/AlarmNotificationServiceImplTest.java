package org.apollo.data.gateway.domain.service.openapi;

import com.alibaba.fastjson.JSONObject;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AlarmNotificationServiceImplTest {

    @Test
    void dingTalkSendUsesAlarmChannelRobotUrlWithoutPersistingPushLog() {
        AtomicReference<ClientRequest> capturedRequest = new AtomicReference<>();
        AlarmNotificationServiceImpl service = service(
                capturedRequest,
                ClientResponse.create(HttpStatus.OK)
                        .body("{\"errcode\":0,\"errmsg\":\"ok\"}")
                        .build());

        StepVerifier.create(service.sendDingTalk(dingTalkDto(), "127.0.0.1"))
                .expectNextMatches(AlarmPushResultVO::getSuccess)
                .verifyComplete();

        assertThat(capturedRequest.get().url().toString())
                .startsWith("https://oapi.dingtalk.com/robot/send?access_token=token-secret")
                .contains("sign=sign-secret")
                .contains("timestamp=timestamp-secret");
    }

    @Test
    void wechatSendUsesAlarmChannelRobotUrl() {
        AtomicReference<ClientRequest> capturedRequest = new AtomicReference<>();
        AlarmNotificationServiceImpl service = service(
                capturedRequest,
                ClientResponse.create(HttpStatus.OK)
                        .body("{\"errcode\":0,\"errmsg\":\"ok\"}")
                        .build());

        StepVerifier.create(service.sendWechat(wechatDto(), "127.0.0.1"))
                .expectNextMatches(AlarmPushResultVO::getSuccess)
                .verifyComplete();

        assertThat(capturedRequest.get().url().toString())
                .isEqualTo("https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=wechat-token-secret");
    }

    @Test
    void non2xxResponseReturnsHttpFailureEvenWhenBodyErrcodeIsZero() {
        AlarmNotificationServiceImpl service = service(
                new AtomicReference<>(),
                ClientResponse.create(HttpStatus.TOO_MANY_REQUESTS)
                        .body("{\"errcode\":0,\"errmsg\":\"ok\"}")
                        .build());

        StepVerifier.create(service.sendDingTalk(dingTalkDto(), "127.0.0.1"))
                .expectNextMatches(result -> !result.getSuccess()
                        && "HTTP_429".equals(result.getErrorMessage()))
                .verifyComplete();
    }

    @Test
    void nullContentReturnsFailureWithoutIssuingWebhookRequest() {
        AtomicReference<ClientRequest> capturedRequest = new AtomicReference<>();
        AlarmNotificationServiceImpl service = service(
                capturedRequest,
                ClientResponse.create(HttpStatus.OK)
                        .body("{\"errcode\":0,\"errmsg\":\"ok\"}")
                        .build());
        DingTalkPushDTO dto = dingTalkDto();
        dto.setContent(null);

        StepVerifier.create(service.sendDingTalk(dto, "127.0.0.1"))
                .expectNextMatches(result -> !result.getSuccess()
                        && "告警推送内容不能为空".equals(result.getErrorMessage()))
                .verifyComplete();

        assertThat(capturedRequest.get()).isNull();
    }

    private static AlarmNotificationServiceImpl service(AtomicReference<ClientRequest> capturedRequest,
                                                        ClientResponse response) {
        ExchangeFunction exchangeFunction = request -> {
            capturedRequest.set(request);
            return Mono.just(response);
        };
        WebClient webClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .build();
        return new AlarmNotificationServiceImpl(webClient);
    }

    private static DingTalkPushDTO dingTalkDto() {
        DingTalkPushDTO dto = new DingTalkPushDTO();
        dto.setAccessToken("token-secret");
        dto.setSign("sign-secret");
        dto.setTimestamp("timestamp-secret");
        dto.setContent(JSONObject.parseObject("{\"msgtype\":\"text\",\"text\":{\"content\":\"hello\"}}"));
        return dto;
    }

    private static WechatPushDTO wechatDto() {
        WechatPushDTO dto = new WechatPushDTO();
        dto.setAccessToken("wechat-token-secret");
        dto.setContent(JSONObject.parseObject("{\"msgtype\":\"text\",\"text\":{\"content\":\"hello\"}}"));
        return dto;
    }
}
