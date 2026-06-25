package org.apollo.data.gateway.infrastructure.framework.workflow;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 工作流运行期指标埋点服务。
 * <p>
 * 统一管理工作流路由缓存命中、节点状态流转、幂等冲突等 Micrometer 指标，
 * 供 Prometheus 采集和告警规则使用。
 *
 * @author zhouxinlei
 * @since 2026-06-21
 */
@Slf4j
@Service
public class WorkflowMetricsService {

    private static final String METRIC_PREFIX = "data_gateway_workflow";

    private final MeterRegistry meterRegistry;

    @Autowired
    public WorkflowMetricsService(@Autowired(required = false) MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 记录路由缓存命中结果。
     *
     * @param routeType 路由类型：model / workflow
     * @param result    命中结果：hit / miss / empty
     */
    public void recordRouteCache(String routeType, String result) {
        incrementCounter("route_cache", Tags.of("type", routeType, "result", result));
    }

    /**
     * 记录节点状态流转。
     *
     * @param nodeType 节点类型：START / TASK / END
     * @param status   目标状态：READY / RUNNING / SUCCESS / FAILED / SKIPPED
     */
    public void recordNodeStatusTransition(String nodeType, String status) {
        incrementCounter("node_status", Tags.of("node_type", nodeType, "status", status));
    }

    /**
     * 记录实例状态流转。
     *
     * @param status 目标状态：RUNNING / SUCCESS / FAILED
     */
    public void recordInstanceStatusTransition(String status) {
        incrementCounter("instance_status", Tags.of("status", status));
    }

    /**
     * 记录幂等冲突次数。
     *
     * @param source 来源：redis / mongo
     */
    public void recordIdempotentConflict(String source) {
        incrementCounter("idempotent_conflict", Tags.of("source", source));
    }

    /**
     * 记录补偿对账执行结果。
     *
     * @param scanned    扫描到的超时节点数
     * @param reconciled 成功修正的节点数
     */
    public void recordReconcile(int scanned, int reconciled) {
        if (meterRegistry == null) {
            return;
        }
        meterRegistry.gauge(METRIC_PREFIX + "_reconcile_scanned", scanned);
        meterRegistry.gauge(METRIC_PREFIX + "_reconcile_fixed", reconciled);
    }

    /**
     * 记录路由解析耗时。
     */
    public Timer.Sample startRouteResolveTimer() {
        if (meterRegistry == null) {
            return null;
        }
        return Timer.start(meterRegistry);
    }

    public void stopRouteResolveTimer(Timer.Sample sample, String result) {
        if (sample == null || meterRegistry == null) {
            return;
        }
        sample.stop(Timer.builder(METRIC_PREFIX + "_route_resolve_duration")
                .tags(Tags.of("result", result))
                .register(meterRegistry));
    }

    private void incrementCounter(String name, Tags tags) {
        if (meterRegistry == null) {
            return;
        }
        Counter.builder(METRIC_PREFIX + "_" + name)
                .tags(tags)
                .register(meterRegistry)
                .increment();
    }
}
