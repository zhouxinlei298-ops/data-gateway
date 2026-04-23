package org.apollo.data.gateway.infrastructure.framework.config;

import cn.hutool.core.net.NetUtil;
import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.system.SystemUtil;
import com.github.sparkzxl.alarm.entity.AlarmRequest;
import com.github.sparkzxl.alarm.enums.MessageSubType;
import com.github.sparkzxl.alarm.send.AlarmClient;
import com.github.sparkzxl.core.util.DateUtils;
import com.google.common.collect.Maps;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * description: 应用上下线通知
 *
 * @author zhouxinlei
 * @since 2022-12-14 17:29:41
 */
@Component
@RequiredArgsConstructor
public class ApplicationDownNoticeLifecycle implements SmartLifecycle {
    private final AtomicBoolean running = new AtomicBoolean(false);
    @Autowired(required = false)
    private final AlarmClient alarmClient;
    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.profiles.active}")
    private String environment;

    @Value("${server.port}")
    private int port;

    @Override
    public void start() {
        if (this.running.compareAndSet(false, true)) {
            AlarmRequest request = new AlarmRequest();
            request.setTitle("服务上线通知");
            String messageTemplate =
                    "> · 应用： <font color=\"#1890ff\">#{[applicationName]}</font>\n" +
                            "> · 环境： <font color=\"#1890ff\">#{[environment]}</font>\n" +
                            "> · 地区： <font color=\"#1890ff\">#{[areaName]}</font>\n" +
                            "> · 启动时间： #{[startTime]}\n" +
                            "> · 健康检查： #{[healthCheckEndpoint]}\n" +
                            "> · 服务状态：  <font color=\"#52C41A\">#{[applicationStatus]}</font>";

            request.setContent(messageTemplate);
            Map<String, Object> variables = Maps.newHashMap();
            variables.put("applicationName", applicationName);
            variables.put("environment", environment);
            variables.put("startTime", DateUtils.now());
            variables.put("systemEnvironment", SystemUtil.getOsInfo().getName());
            String hostAddress = NetUtil.getLocalhostStr();
            String url = UrlBuilder.of().setHost(hostAddress).setPort(port).build();
            variables.put("healthCheckEndpoint", StrFormatter.format("{}actuator/health", url));
            variables.put("applicationStatus", "已上线");
            request.setVariables(variables);
            alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        }
    }

    @Override
    public void stop() {
        if (this.running.compareAndSet(true, false)) {
            AlarmRequest request = new AlarmRequest();
            request.setTitle("服务下线通知");
            String messageTemplate =
                    "> · 应用： <font color=\"#1890ff\">#{[applicationName]}</font>\n" +
                            "> · 环境： <font color=\"#1890ff\">#{[environment]}</font>\n" +
                            "> · 地区： <font color=\"#1890ff\">#{[areaName]}</font>\n" +
                            "> · 服务状态：  <font color=\"#ff4837\">#{[applicationStatus]}</font>";

            request.setContent(messageTemplate);
            request.setAtAll(true);
            Map<String, Object> variables = Maps.newHashMap();
            variables.put("applicationName", applicationName);
            variables.put("environment", environment);
            variables.put("applicationStatus", "已下线");
            request.setVariables(variables);
            alarmClient.designatedRobotSend("business", MessageSubType.MARKDOWN, request);
        }
    }

    @Override
    public boolean isRunning() {
        return this.running.get();
    }

    @Override
    public int getPhase() {
        //在 WebServerGracefulShutdownLifecycle 那一组之后
        return SmartLifecycle.DEFAULT_PHASE - 1;
    }
}
