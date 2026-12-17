package org.apollo.data.gateway.infrastructure.framework.filter;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.Scannable;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;

/**
 * 热点链路专用阻塞调度器装配（性能优化 T5，方案 4.2.4）。
 * <p>
 * {@code ApiFilterExecutionSupport} 由默认 {@code Schedulers.boundedElastic()} 改为注入本
 * 配置创建的 {@code gateway-blocking} 池：{@code newBoundedElastic(max(10×CPU, threadCapFloor),
 * maxQueueSize, threadNamePrefix)}，参数经 {@code data-gateway.performance.blocking-scheduler.*}
 * 支持 Nacos 热更新（rebind 后重建调度器并重新注入，默认实例由 {@code use} 释放）。
 * <p>
 * 观测（先观测后调参，评审结论）：
 * <ul>
 *   <li>{@code gateway.scheduler.queue.size}：排队任务深度（Reactor {@link Scannable} 公共 API，
 *       BUFFERED 属性对应池的待处理任务总数）；</li>
 *   <li>{@code gateway.scheduler.threads.total} / {@code gateway.scheduler.threads.active}：
 *       池内线程总数 / 活跃（RUNNABLE）线程数（按线程名前缀经 ThreadMXBean 统计）。</li>
 * </ul>
 * 说明：任务书点名的 {@code reactor-micrometer} 依赖在本机私服与 Maven Central 均不可得
 * （2026-12-12 实测 404；reactor-core 3.8 的 {@code BoundedElasticScheduler} 估算方法亦已
 * 收缩为包私有），本指标以已在依赖树中的 micrometer-core + 公共 Scannable/ThreadMXBean
 * API 等价实现，验收口径（Prometheus 可见 scheduler 队列/活跃线程指标）不变。
 * <p>
 * 其余 6 处默认调度器调用点（TaskRuntimeDataProducer / TransformTaskDailyStatsProducer /
 * RpcExecutor×2 / TaskRpcExecutionService×2）属非热点链路，本期不改（见方案 4.2.4）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GatewayPerformanceProperties.class)
public class GatewayBlockingSchedulerConfiguration {

    @Bean
    public Scheduler gatewayBlockingScheduler(GatewayPerformanceProperties properties, MeterRegistry meterRegistry) {
        GatewayPerformanceProperties.BlockingScheduler config = properties.getBlockingScheduler();
        Scheduler scheduler = Schedulers.newBoundedElastic(
                Math.max(Runtime.getRuntime().availableProcessors() * config.getThreadCapCpuFactor(),
                        config.getThreadCapFloor()),
                config.getMaxQueueSize(),
                config.getThreadNamePrefix());
        ApiFilterExecutionSupport.use(scheduler);

        Gauge.builder("gateway.scheduler.queue.size", () -> queueSize(scheduler))
                .description("gateway-blocking scheduler pending task queue size")
                .register(meterRegistry);
        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        Gauge.builder("gateway.scheduler.threads.total",
                        () -> countPrefixedThreads(threadMXBean, config.getThreadNamePrefix(), null))
                .description("gateway-blocking scheduler total worker threads")
                .register(meterRegistry);
        Gauge.builder("gateway.scheduler.threads.active",
                        () -> countPrefixedThreads(threadMXBean, config.getThreadNamePrefix(), "RUNNABLE"))
                .description("gateway-blocking scheduler active (RUNNABLE) worker threads")
                .register(meterRegistry);
        return scheduler;
    }

    /** 队列深度：经 Scannable 公共 API 读取 BUFFERED 属性（池待处理任务总数）。 */
    private static long queueSize(Scheduler scheduler) {
        Scannable scannable = Scannable.from(scheduler);
        Number buffered = scannable.scan(Scannable.Attr.BUFFERED);
        return buffered == null ? 0L : buffered.longValue();
    }

    /** 按线程名前缀统计调度器线程；stateFilter 为 null 时不区分状态。 */
    private static int countPrefixedThreads(ThreadMXBean threadMXBean, String prefix, String stateFilter) {
        long[] ids = threadMXBean.getAllThreadIds();
        ThreadInfo[] infos = threadMXBean.getThreadInfo(ids, 0);
        int count = 0;
        for (ThreadInfo info : infos) {
            if (info == null || !info.getThreadName().startsWith(prefix)) {
                continue;
            }
            if (stateFilter == null || stateFilter.equals(info.getThreadState().name())) {
                count++;
            }
        }
        return count;
    }
}
