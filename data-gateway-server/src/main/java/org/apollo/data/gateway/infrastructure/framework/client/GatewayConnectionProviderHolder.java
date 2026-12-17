package org.apollo.data.gateway.infrastructure.framework.client;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import reactor.netty.resources.ConnectionProvider;

import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 全局共享连接池持有者（性能优化 T5，方案 4.2.3）。
 * <p>
 * 所有 WebClient（默认 bean 与 per-host 命名子上下文）统一取用本持有者持有的
 * {@code gateway-global} ConnectionProvider——连接总数有界（maxConnections=300 初始、
 * pendingAcquireMaxCount=500、maxIdleTime=60s、lifo），禁止按目标地址建独立池。
 * per-host 命名子上下文仅保留超时隔离（connectTimeout/responseTimeout）。
 * <p>
 * 热更新：Nacos 下发 {@code webclient.pool.*} 变更经 spring-cloud 触发
 * {@link EnvironmentChangeEvent}，本持有者以新参数重建 provider，并销毁全部
 * WebClient 命名子上下文（低频管理操作），后续请求重建时连接到新 provider；
 * 旧 provider 延迟优雅关闭（30s 宽限在途请求）。
 * <p>
 * 目标地址数量观测：注册 {@code gateway.webclient.target.contexts} gauge
 * （命名子上下文数 = 已出现的目标地址数），超配置阈值限频打 WARN。
 * 开关 {@code webclient.pool.enabled=false} 时持有者返回 null，
 * WebClient 装配回退 Reactor Netty 默认全局池（现状行为）。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Slf4j
@Component
public class GatewayConnectionProviderHolder implements ApplicationListener<EnvironmentChangeEvent> {

    private static final long WARN_INTERVAL_MILLIS = 60_000;

    private final WebClientConfigurationProperties properties;
    private final WebClientNamedContextFactory namedContextFactory;
    private final AtomicLong lastWarnAt = new AtomicLong();

    private volatile ConnectionProvider current;

    public GatewayConnectionProviderHolder(WebClientConfigurationProperties properties,
                                           WebClientNamedContextFactory namedContextFactory,
                                           MeterRegistry meterRegistry) {
        this.properties = properties;
        this.namedContextFactory = namedContextFactory;
        this.current = properties.getPool().isEnabled() ? build(properties) : null;
        Gauge.builder("gateway.webclient.target.contexts", namedContextFactory,
                        factory -> factory.getContextNames().size())
                .description("WebClient named child contexts count (= distinct target addresses seen)")
                .register(meterRegistry);
    }

    /**
     * 取当前全局连接池；开关关闭（或池未初始化）时返回 null，由装配方回退默认池。
     *
     * @return 当前 ConnectionProvider，或 null（回退现状）
     */
    public ConnectionProvider current() {
        return current;
    }

    @Override
    public void onApplicationEvent(EnvironmentChangeEvent event) {
        Set<String> changedKeys = event.getKeys();
        if (changedKeys == null || changedKeys.stream().noneMatch(key -> key.startsWith("webclient.pool"))) {
            return;
        }
        if (!properties.getPool().isEnabled()) {
            // 开关热关闭：清空显式池并销毁子上下文，装配方后续回退默认池
            disposeQuietly(current);
            current = null;
            destroyChildContexts();
            log.info("[gateway-global] 显式连接池已按配置关闭，回退 Reactor Netty 默认全局池");
            return;
        }
        ConnectionProvider old = this.current;
        ConnectionProvider rebuilt = build(properties);
        this.current = rebuilt;
        if (old != null) {
            disposeQuietly(old);
        }
        // 命名子上下文缓存的 WebClient 仍连接旧池：全部销毁，后续请求按新池重建
        destroyChildContexts();
        log.info("[gateway-global] 连接池已按 Nacos 热更新重建: maxConnections={}, pendingAcquireMaxCount={}, maxIdleTime={}s",
                properties.getPool().getMaxConnections(),
                properties.getPool().getPendingAcquireMaxCount(),
                properties.getPool().getMaxIdleTime().getSeconds());
        warnIfTargetsExceedThreshold(namedContextFactory.getContextNames().size());
    }

    /** 构建全局共享池：gateway-global，参数全部来自配置属性。 */
    private ConnectionProvider build(WebClientConfigurationProperties properties) {
        WebClientConfigurationProperties.Pool pool = properties.getPool();
        ConnectionProvider.Builder builder = ConnectionProvider.builder("gateway-global")
                .maxConnections(pool.getMaxConnections())
                .pendingAcquireMaxCount(pool.getPendingAcquireMaxCount())
                .maxIdleTime(pool.getMaxIdleTime());
        return pool.isLifo() ? builder.lifo().build() : builder.fifo().build();
    }

    private void destroyChildContexts() {
        Set<String> names = namedContextFactory.getContextNames();
        if (!names.isEmpty()) {
            // NamedContextFactory 仅提供全量销毁；低频管理操作，可接受短暂子上下文重建
            namedContextFactory.destroy();
        }
    }

    private void disposeQuietly(ConnectionProvider provider) {
        if (provider == null) {
            return;
        }
        try {
            // reactor-netty 1.2 的 disposeLater() 自带优雅关闭语义（等待在途连接归还），
            // 超过宽限期的在途请求按连接关闭兜底
            provider.disposeLater().subscribe(
                    null, error -> log.warn("[gateway-global] 旧连接池关闭异常", error));
        } catch (Exception error) {
            log.warn("[gateway-global] 旧连接池关闭调度失败", error);
        }
    }

    /** 目标地址数量超阈值限频告警（60s 内最多一条 WARN）。 */
    private void warnIfTargetsExceedThreshold(int targetContexts) {
        int threshold = properties.getPool().getTargetContextsAlertThreshold();
        if (threshold <= 0 || targetContexts <= threshold) {
            return;
        }
        long now = System.currentTimeMillis();
        long last = lastWarnAt.get();
        if (now - last >= WARN_INTERVAL_MILLIS && lastWarnAt.compareAndSet(last, now)) {
            log.warn("WebClient 目标地址数量 {} 超过告警阈值 {}，请检查任务目标登记是否异常扩散",
                    targetContexts, threshold);
        }
    }
}
