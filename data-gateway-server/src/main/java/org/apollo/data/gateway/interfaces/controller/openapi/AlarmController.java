package org.apollo.data.gateway.interfaces.controller.openapi;

import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.http.ContentType;
import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson.JSONObject;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.constant.AppConstant;
import org.phoenix.annotation.response.Response;
import org.springframework.web.bind.annotation.*;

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
public class AlarmController {

    /**
     * 接收钉钉告警消息
     *
     * @param jsonObject 入参
     * @return boolean
     */
    @PostMapping("dingTalk")
    public boolean sendDingTalkNotice(@RequestParam("access_token") String token,
                                      @RequestParam("sign") String sign,
                                      @RequestParam("timestamp") String timestamp,
                                      @RequestBody JSONObject jsonObject) {
        String dingTalkUrl = "https://oapi.dingtalk.com/robot/send";

        UrlBuilder urlBuilder = UrlBuilder.of(dingTalkUrl);
        urlBuilder.addQuery(AppConstant.ACCESS_TOKEN, token);
        urlBuilder.addQuery(AppConstant.SIGN, sign);
        urlBuilder.addQuery(AppConstant.TIMESTAMP, timestamp);
        String body = HttpRequest.post(urlBuilder.toString())
                .contentType(ContentType.JSON.getValue())
                .body(jsonObject.toJSONString())
                .execute()
                .body();
        if (log.isDebugEnabled()) {
            log.debug("dingtalk send message call 【{}】, param:{}, resp:{}", urlBuilder, jsonObject.toJSONString(), body);
        }
        return true;
    }

    /**
     * 接收企业微信告警消息
     *
     * @param jsonObject 入参
     * @return boolean
     */
    @PostMapping("wechat")
    public boolean sendWechatNotice(@RequestParam("access_token") String token,
                                    @RequestBody JSONObject jsonObject) {
        String wechatUrl = "https://qyapi.weixin.qq.com/cgi-bin/webhook/send";

        UrlBuilder urlBuilder = UrlBuilder.of(wechatUrl);
        urlBuilder.addQuery("key", token);
        String body = HttpRequest.post(urlBuilder.toString())
                .contentType(ContentType.JSON.getValue())
                .body(jsonObject.toJSONString())
                .execute()
                .body();
        if (log.isDebugEnabled()) {
            log.debug("wechat send message call 【{}】, param:{}, resp:{}", urlBuilder, jsonObject.toJSONString(), body);
        }
        return true;
    }
}
