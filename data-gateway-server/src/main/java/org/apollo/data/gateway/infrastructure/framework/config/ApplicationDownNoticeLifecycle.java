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

    /**
     * 服务运行状态标志，true 表示正在运行，false 表示已停止
     */
    private final AtomicBoolean running = new AtomicBoolean(false);

    /**
     * 告警客户端，用于发送上下线通知消息，可选依赖
     */
    @Autowired(required = false)
    private final AlarmClient alarmClient;

    /**
     * 当前应用名称，从配置 spring.application.name 读取
     */
    @Value("${spring.application.name}")
    private String applicationName;

    /**
     * 当前运行环境（如 dev、test、prod），从配置 spring.profiles.active 读取
     */
    @Value("${spring.profiles.active}")
    private String environment;

    /**
     * 当前服务端口，用于拼接健康检查地址
     */
    @Value("${server.port}")
    private int port;

    /**
     * 启动生命周期，发送服务上线通知。
     * <p>
     * 当服务启动完成时，通过告警客户端发送包含应用名称、环境、启动时间、
     * 健康检查地址和服务状态的 Markdown 格式上线通知。
     * 使用 CAS 操作确保只会触发一次上线通知。
     * </p>
     */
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

    /**
     * 停止生命周期，发送服务下线通知。
     * <p>
     * 当服务即将关闭时，通过告警客户端发送包含应用名称、环境和服务状态的
     * Markdown 格式下线通知，并 @all 相关人员。
     * 使用 CAS 操作确保只会触发一次下线通知。
     * </p>
     */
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

    /**
     * 判断服务是否正在运行。
     *
     * @return true 表示服务正在运行，false 表示已停止
     */
    @Override
    public boolean isRunning() {
        return this.running.get();
    }

    /**
     * 获取生命周期阶段值。
     * <p>
     * 设置为 {@link SmartLifecycle#DEFAULT_PHASE} - 1，确保在 WebServerGracefulShutdownLifecycle
     * 那一组之后执行，即先完成优雅停机再触发下线通知。
     * </p>
     *
     * @return 生命周期阶段值，值越小越晚执行
     */
    @Override
    public int getPhase() {
        //在 WebServerGracefulShutdownLifecycle 那一组之后
        return SmartLifecycle.DEFAULT_PHASE - 1;
    }
}
