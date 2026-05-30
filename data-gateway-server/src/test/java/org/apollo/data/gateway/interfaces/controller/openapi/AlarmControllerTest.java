package org.apollo.data.gateway.interfaces.controller.openapi;

import com.alibaba.fastjson.JSONObject;
import jakarta.servlet.http.HttpServletRequest;
import org.apollo.data.gateway.application.service.openapi.AlarmNotificationService;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlarmControllerTest {

    @Test
    void dingTalkEndpointReturnsMonoAndDelegatesReactiveSendOnSubscription() throws Exception {
        AlarmNotificationService alarmNotificationService = mock(AlarmNotificationService.class);
        when(alarmNotificationService.sendDingTalk(any(DingTalkPushDTO.class), anyString()))
                .thenReturn(Mono.just(success()));
        AlarmController controller = new AlarmController(alarmNotificationService);

        Mono<Boolean> result = controller.sendDingTalkNotice(
                "token-1",
                "sign-1",
                "timestamp-1",
                new JSONObject(),
                servletRequest());

        assertReactiveReturnType("sendDingTalkNotice");
        verify(alarmNotificationService, never()).sendDingTalk(any(DingTalkPushDTO.class), anyString());
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();
        verify(alarmNotificationService).sendDingTalk(any(DingTalkPushDTO.class), anyString());
    }

    @Test
    void wechatEndpointReturnsMonoAndDelegatesReactiveSendOnSubscription() throws Exception {
        AlarmNotificationService alarmNotificationService = mock(AlarmNotificationService.class);
        when(alarmNotificationService.sendWechat(any(WechatPushDTO.class), anyString()))
                .thenReturn(Mono.just(success()));
        AlarmController controller = new AlarmController(alarmNotificationService);

        Mono<Boolean> result = controller.sendWechatNotice(
                "token-1",
                new JSONObject(),
                servletRequest());

        assertReactiveReturnType("sendWechatNotice");
        verify(alarmNotificationService, never()).sendWechat(any(WechatPushDTO.class), anyString());
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();
        verify(alarmNotificationService).sendWechat(any(WechatPushDTO.class), anyString());
    }

    private static void assertReactiveReturnType(String methodName) throws NoSuchMethodException {
        Method method = switch (methodName) {
            case "sendDingTalkNotice" -> AlarmController.class.getMethod(
                    methodName, String.class, String.class, String.class, JSONObject.class, HttpServletRequest.class);
            case "sendWechatNotice" -> AlarmController.class.getMethod(
                    methodName, String.class, JSONObject.class, HttpServletRequest.class);
            default -> throw new IllegalArgumentException("Unsupported method: " + methodName);
        };
        assertThat(method.getReturnType()).isEqualTo(Mono.class);
    }

    private static HttpServletRequest servletRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("127.0.0.1");
        return request;
    }

    private static AlarmPushResultVO success() {
        AlarmPushResultVO result = new AlarmPushResultVO();
        result.setSuccess(true);
        return result;
    }
}
