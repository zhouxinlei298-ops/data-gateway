package org.apollo.data.gateway.infrastructure.framework.notice.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.http.HttpStatus;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.google.common.collect.Maps;
import org.apollo.data.gateway.infrastructure.entity.mongo.TransformTaskLogDocument;
import org.apollo.data.gateway.infrastructure.framework.notice.AlarmSendNoticeService;
import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 告警通知 服务实现类
 *
 * @author zhouxinlei
 * @since 2025-06-19 15:37:35
 */
@Service
public class AlarmSendNoticeServiceImpl implements AlarmSendNoticeService {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.profiles.active}")
    private String environment;

    @Autowired(required = false)
    private AlarmClient alarmClient;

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
