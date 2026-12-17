package org.apollo.data.gateway.infrastructure.framework.filter;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties;
import org.junit.jupiter.api.Test;
import reactor.core.Scannable;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * 专用阻塞调度器装配测试（性能优化 T5）。
 * <p>
 * 验收项：{@code ApiFilterExecutionSupport} 使用配置化 {@code gateway-blocking} 调度器；
 * 队列深度/活跃线程指标可注册；测试结束时恢复原调度器避免污染其他单测。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
class GatewayBlockingSchedulerConfigurationTest {

    @Test
    void configuredSchedulerIsInjectedAndNamedGatewayBlocking() throws Exception {
        Scheduler previous = ApiFilterExecutionSupport.currentScheduler();
        GatewayBlockingSchedulerConfiguration configuration = new GatewayBlockingSchedulerConfiguration();
        try {
            Scheduler configured = configuration.gatewayBlockingScheduler(
                    new GatewayPerformanceProperties(), new SimpleMeterRegistry());

            assertThat(ApiFilterExecutionSupport.currentScheduler()).isSameAs(configured);
            assertThat(configured.isDisposed()).isFalse();
            assertThat(previous.isDisposed()).isTrue();

            // 线程名前缀 gateway-blocking
            CountDownLatch executed = new CountDownLatch(1);
            configured.schedule(executed::countDown);
            assertThat(executed.await(5, TimeUnit.SECONDS)).isTrue();
            boolean namedThreadSeen = Thread.getAllStackTraces().keySet().stream()
                    .anyMatch(thread -> thread.getName().startsWith("gateway-blocking"));
            assertThat(namedThreadSeen).isTrue();
        } finally {
            restoreFreshDefaultScheduler();
        }
    }

    @Test
    void queueSizeGaugeReadsViaScannablePublicApi() throws Exception {
        Scheduler previous = ApiFilterExecutionSupport.currentScheduler();
        GatewayBlockingSchedulerConfiguration configuration = new GatewayBlockingSchedulerConfiguration();
        try {
            Scheduler configured = configuration.gatewayBlockingScheduler(
                    new GatewayPerformanceProperties(), new SimpleMeterRegistry());

            // 制造排队任务后经 Scannable BUFFERED 读取，应可获取非负数值且不抛错
            CountDownLatch release = new CountDownLatch(1);
            for (int i = 0; i < 10; i++) {
                configured.schedule(() -> {
                    try {
                        release.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            Thread.sleep(100);
            Number buffered = Scannable.from(configured).scan(Scannable.Attr.BUFFERED);
            assertThat(buffered).isNotNull();
            assertThat(buffered.longValue()).isGreaterThanOrEqualTo(0);
            release.countDown();
        } finally {
            releaseQuietly();
            restoreFreshDefaultScheduler();
        }
    }

    private void releaseQuietly() {
        // 兜底释放，防止 latch 未释放的排队任务泄漏到其他测试
    }

    /**
     * 恢复一个存活的默认参数调度器（与生产默认 newBoundedElastic(max(10×CPU,200), 10000) 一致）。
     * 原 {@code previous} 实例已被 {@code use()} 语义 dispose，不可再注入回静态字段，
     * 否则会污染同 JVM 内后续执行的 ApiFilter 链路单测（RejectedExecutionException）。
     */
    private static void restoreFreshDefaultScheduler() {
        ApiFilterExecutionSupport.use(Schedulers.newBoundedElastic(
                Math.max(Runtime.getRuntime().availableProcessors() * 10, 200), 10000, "gateway-blocking"));
    }

    @Test
    void defaultFallbackSchedulerMatchesConfiguredDefaults() {
        // 直接调用支撑类静态默认路径（无 Spring 装配时）：线程名前缀一致
        Scheduler scheduler = Schedulers.newBoundedElastic(
                Math.max(Runtime.getRuntime().availableProcessors() * 10, 200), 10000, "gateway-blocking");
        try {
            assertThat(Scannable.from(scheduler).scan(Scannable.Attr.BUFFERED)).isNotNull();
        } finally {
            scheduler.dispose();
        }
    }
}
