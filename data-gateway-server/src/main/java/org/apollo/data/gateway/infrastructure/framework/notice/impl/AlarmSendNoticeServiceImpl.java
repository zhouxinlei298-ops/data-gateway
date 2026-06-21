package org.apollo.data.gateway.infrastructure.framework.notice.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.http.HttpStatus;
import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.google.common.collect.Maps;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 告警通知服务实现类
 * <p>
 * 当转换任务执行失败（响应状态码非 200）时，通过 phoenix-alarm 框架的 {@link AlarmClient}
 * 发送 Markdown 格式的告警通知，包含应用名称、环境、接口编码、失败原因等关键信息。
 * 通知发送不影响任务执行主流程。
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-19 15:37:35
 */
@Service
public class AlarmSendNoticeServiceImpl implements AlarmSendNoticeService {

    /**
     * 当前应用名称，用于告警消息中标识来源
     */
    @Value("${spring.application.name}")
    private String applicationName;

    /**
     * 当前运行环境（dev/test/prod），用于告警消息中标识环境
     */
    @Value("${spring.profiles.active}")
    private String environment;

    /**
     * 告警客户端，可选依赖（未配置告警时不会注入）
     */
    @Autowired(required = false)
    private AlarmClient alarmClient;

    /**
     * 发送告警通知
     * <p>
     * 当任务日志的响应状态码非 200 时，构建包含应用、环境、接口信息、失败原因的
     * Markdown 格式告警消息，通过指定机器人（business）发送。
     * </p>
     *
     * @param transformTaskLog 转换任务日志文档，包含执行状态、错误信息等
     */
    @Override
    public void sendNotice(TransformTaskLogDocument transformTaskLog) {
        Integer responseStatus = transformTaskLog.getResponseStatus();
        if (responseStatus != null && responseStatus != HttpStatus.HTTP_OK) {
            AlarmRequest request = new AlarmRequest();
            request.setTitle("数据网关平台失败告警");
            String messageTemplate = "> - 应用：<font color=\"#1890ff\">#{[applicationName]}</font>\n" +
                    "> - 环境：<font color=\"#81C784\">#{[environment]}</font>\n" +
                    "- 任务日志ID：**#{[taskLogId]}**\n" +
                    "- 接口编码：**#{[apiCode]}**\n" +
                    "- 接口名称：**#{[apiName]}**\n" +
                    "- 接口地址：**#{[apiUrl]}**\n" +
                    "- 执行状态：**#{[executeStatus]}**\n" +
                    "- 请求时间：**#{[executeTime]}**\n";
            Map<String, Object> variables = Maps.newHashMap();
            variables.put("applicationName", applicationName);
            variables.put("environment", environment);
            variables.put("taskLogId", transformTaskLog.getId());
            variables.put("apiCode", transformTaskLog.getModelCode());
            variables.put("apiName", transformTaskLog.getModelName());
            variables.put("apiUrl", transformTaskLog.getRequestUrl());
            variables.put("executeTime", DateUtil.now());
            messageTemplate = messageTemplate + "- 失败原因：\n```\n#{[errorMessage]}\n```\n";
            String errorMessage = transformTaskLog.getErrorMessage();
            variables.put("errorMessage", errorMessage);
            variables.put("executeStatus", "失败");
            request.setVariables(variables);
            request.setContent(messageTemplate);
            alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        }
    }
}
