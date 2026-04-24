package org.apollo.data.gateway.infrastructure.framework.config;

import com.github.sparkzxl.alarm.send.AlarmClient;
import com.google.common.collect.Maps;
import lombok.extern.slf4j.Slf4j;
import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;

import com.github.sparkzxl.log.entity.RequestInfoLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-07-30 09:37:50
 */
@Slf4j
@Component
public class HttpRequestLogHandler {

    @Autowired(required = false)
    private AlarmClient alarmClient;

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.profiles.active}")
    private String environment;

    public Consumer<RequestInfoLog> getConsumer() {
        return requestInfoLog -> {
            log.info("请求接口名【{}】,请求IP【{}】,请求接口：【{}】请求耗时：【{}】,请求入参【{}】",
                    requestInfoLog.getCategory(),
                    requestInfoLog.getIp(),
                    requestInfoLog.getRequestUrl(),
                    requestInfoLog.getConsumingTime(),
                    requestInfoLog.getRequestParams());
            long maxThreshold = TimeUnit.SECONDS.toMillis(5);
            if (requestInfoLog.getConsumingTime() != null && requestInfoLog.getConsumingTime() > maxThreshold) {
                AlarmRequest request = new AlarmRequest();
                request.setTitle("接口耗时通知");
                String messageTemplate =
                        "> - 应用： <font color=\"#1890ff\">#{[applicationName]}</font>\n" +
                                "> - 环境： <font color=\"#1890ff\">#{[environment]}</font>\n" +
                                "> - 租户ID： <font color=\"#1890ff\">#{[tenantId]}</font>\n" +
                                "> - 追踪ID： <font color=\"#1890ff\">#{[traceId]}</font>\n" +
                                "> - 请求接口名： <font color=\"#1890ff\">#{[category]}</font>\n" +
                                "> - 请求IP： <font color=\"#1890ff\">#{[category]}</font>\n" +
                                "> - 请求接口： <font color=\"#1890ff\">#{[requestUrl]}</font>\n" +
                                "> - 执行耗时： #{[consumingTime]}\n" +
                                "> - 发生时间： #{[startTime]}\n" +
                                "> - 结束时间： #{[endTime]}\n";

                request.setContent(messageTemplate);
                Map<String, Object> variables = Maps.newHashMap();
                variables.put("applicationName", applicationName);
                variables.put("environment", environment);
                variables.put("tenantId", requestInfoLog.getTenantId());
                variables.put("traceId", requestInfoLog.getTraceId());
                variables.put("category", requestInfoLog.getCategory());
                variables.put("requestUrl", requestInfoLog.getRequestUrl());
                variables.put("consumingTime", requestInfoLog.getConsumingTime() + "毫秒");
                variables.put("startTime", requestInfoLog.getStartTime());
                variables.put("endTime", requestInfoLog.getFinishTime());
                request.setVariables(variables);
                alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
            }
        };
    }
}
