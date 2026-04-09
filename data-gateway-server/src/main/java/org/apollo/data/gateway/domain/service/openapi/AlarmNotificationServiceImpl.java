package org.apollo.data.gateway.domain.service.openapi;

import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.http.ContentType;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSONObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.domain.model.dto.DingTalkPushDTO;
import org.apollo.data.gateway.domain.model.dto.WechatPushDTO;
import org.apollo.data.gateway.domain.model.vo.AlarmPushResultVO;
import org.apollo.data.gateway.application.service.openapi.AlarmNotificationService;
import org.apollo.data.gateway.application.service.openapi.AlarmPushLogService;
import org.apollo.data.gateway.infrastructure.entity.AlarmPushLogEntity;
import org.apollo.data.gateway.infrastructure.framework.util.AlarmContentExtractor;
import org.apollo.gateway.common.constant.AppConstant;
import org.apollo.gateway.common.enums.AlarmChannel;
import org.apollo.gateway.common.enums.AlarmPushStatus;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.util.NetworkUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

import javax.servlet.http.HttpServletRequest;

/**
 * 告警推送服务实现
 * 封装钉钉和企业微信的推送逻辑，包括日志记录
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmNotificationServiceImpl implements AlarmNotificationService {

    private final AlarmPushLogService alarmPushLogService;
    private final AlarmContentExtractor alarmContentExtractor;

    private static final String DINGTALK_URL = "https://oapi.dingtalk.com/robot/send";
    private static final String WECHAT_URL = "https://qyapi.weixin.qq.com/cgi-bin/webhook/send";

    @Override
    public AlarmPushResultVO sendDingTalk(DingTalkPushDTO dto, HttpServletRequest request) {
        long startTime = System.currentTimeMillis();

        UrlBuilder urlBuilder = UrlBuilder.of(DINGTALK_URL);
        urlBuilder.addQuery(AppConstant.ACCESS_TOKEN, dto.getAccessToken());
        urlBuilder.addQuery(AppConstant.SIGN, dto.getSign());
        urlBuilder.addQuery(AppConstant.TIMESTAMP, dto.getTimestamp());

        return doSend(AlarmChannel.DINGTALK, dto.getContent(), urlBuilder.toString(), startTime, request);
    }

    @Override
    public AlarmPushResultVO sendWechat(WechatPushDTO dto, HttpServletRequest request) {
        long startTime = System.currentTimeMillis();

        UrlBuilder urlBuilder = UrlBuilder.of(WECHAT_URL);
        urlBuilder.addQuery("key", dto.getAccessToken());

        return doSend(AlarmChannel.WECHAT, dto.getContent(), urlBuilder.toString(), startTime, request);
    }

    /**
     * 统一的推送处理逻辑
     */
    private AlarmPushResultVO doSend(AlarmChannel channel, JSONObject content, String requestUrl, long startTime, HttpServletRequest request) {
        AlarmPushLogEntity logEntity = buildLogEntity(channel, content, requestUrl, request);

        try (HttpResponse response = HttpRequest.post(requestUrl)
                .contentType(ContentType.JSON.getValue())
                .body(content.toJSONString())
                .execute()) {

            String body = response.body();
            logEntity.setResponseBody(body);
            logEntity.setConsumingTime(System.currentTimeMillis() - startTime);

            // 解析响应判断是否成功
            JSONObject result = JSONObject.parseObject(body);
            if (result.getInteger("errcode") != 0) {
                logEntity.setStatus(AlarmPushStatus.FAILED.getCode());
                logEntity.setErrorCode(result.getString("errcode"));
                logEntity.setErrorMessage(result.getString("errmsg"));
            } else {
                logEntity.setStatus(AlarmPushStatus.SUCCESS.getCode());
            }

            if (log.isDebugEnabled()) {
                log.debug("{} send message call 【{}】, param:{}, resp:{}",
                    channel.getName(), requestUrl, content.toJSONString(), body);
            }

        } catch (Exception e) {
            logEntity.setStatus(AlarmPushStatus.FAILED.getCode());
            logEntity.setErrorMessage(e.getMessage());
            log.error("{} send error", channel.getName(), e);
        } finally {
            // 异步保存日志到MongoDB
            alarmPushLogService.asyncSave(logEntity);
        }

        // 返回结果
        AlarmPushResultVO resultVO = new AlarmPushResultVO();
        resultVO.setSuccess(AlarmPushStatus.SUCCESS.getCode().equals(logEntity.getStatus()));
        resultVO.setErrorMessage(logEntity.getErrorMessage());
        resultVO.setConsumingTime(logEntity.getConsumingTime());
        return resultVO;
    }

    /**
     * 构建日志实体（使用 AlarmContentExtractor 提取内容）
     */
    private AlarmPushLogEntity buildLogEntity(AlarmChannel channel,
                                              JSONObject content,
                                              String requestUrl,
                                              HttpServletRequest request) {
        AlarmPushLogEntity entity = new AlarmPushLogEntity();
        entity.setTenantId(RequestLocalContextHolder.getTenant());
        entity.setChannel(channel.getCode());
        entity.setChannelName(channel.getName());
        // 保存完整 JSON
        entity.setContent(content.toJSONString());

        // 使用 AlarmContentExtractor 提取内容
        String plainText = alarmContentExtractor.extractPlainText(channel.getCode(), content);
        entity.setPlainText(plainText);

        String title = alarmContentExtractor.extractTitle(channel.getCode(), content);
        entity.setTitle(title);

        String msgType = alarmContentExtractor.getMsgType(content);
        entity.setMsgType(msgType);

        entity.setRequestUrl(requestUrl);
        // 使用 phoenix 框架的 NetworkUtil 获取客户端 IP
        entity.setRequestIp(NetworkUtil.getIpAddress(request));
        entity.setIsDelete(false);
        // 设置过期时间：30天后自动删除
        entity.setExpireAt(LocalDateTime.now().plusDays(30));
        return entity;
    }
}
