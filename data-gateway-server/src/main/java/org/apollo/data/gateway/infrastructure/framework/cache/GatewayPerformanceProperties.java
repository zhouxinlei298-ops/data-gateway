package org.apollo.data.gateway.infrastructure.framework.cache;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 性能优化批次二配置属性（T4 读合并与热点 TTL 兜底）。
 * <p>
 * 全部新增参数配置化 + 开关化：开关关闭即回到现状行为（性能优化方案 ADR-3）。
 * Nacos 热更新经 spring-cloud 的 {@code ConfigurationPropertiesRebinder} 生效。
 *
 * @author zhouxinlei
 * @since 2026-12-12
 */
@Data
@ConfigurationProperties(prefix = "data-gateway.performance")
public class GatewayPerformanceProperties {

    /**
     * pushData 链路早期三键合并读（application_data / api / ip_access_rule）。
     */
    private ReadMerge readMerge = new ReadMerge();

    /**
     * 热点缓存 key 的 Redis 层 TTL 兜底（修复既有永久键仅靠管理面删除的风险）。
     */
    private HotspotTtl hotspotTtl = new HotspotTtl();

    /**
     * 热点链路阻塞调度器显式化（T5，方案 4.2.4）。
     */
    private BlockingScheduler blockingScheduler = new BlockingScheduler();

    /**
     * 验签凭据本地缓存（T3，方案 4.2.1）。骨架态默认关闭：行为与现状直查逐字节一致，
     * 待安全评审结论回传后置为 true 启用（评审材料见 validation/performance-optimization-20261210/t3-credential-cache-security-review.md）。
     */
    private CredentialCache credentialCache = new CredentialCache();

    @Data
    public static class ReadMerge {
        /**
         * 是否启用请求早期合并读；false 时过滤器直接走仓储单键读取（现状行为）。
         */
        private boolean enabled = true;
    }

    @Data
    public static class HotspotTtl {
        /**
         * 是否为热点缓存回填启用 TTL；false 时回填保持无 TTL（现状行为）。
         */
        private boolean enabled = true;
        /**
         * TTL 基准天数（评审拍板 7d）。
         */
        private int baseDays = 7;
        /**
         * 随机抖动小时数（±jitterHours，评审拍板 ±2h，错开批量过期）。
         */
        private int jitterHours = 2;
    }

    @Data
    public static class BlockingScheduler {
        /**
         * 线程数下限（评审拍板 max(10×CPU, 200) 的常量下限）。
         */
        private int threadCapFloor = 200;
        /**
         * CPU 倍数（10×CPU）。
         */
        private int threadCapCpuFactor = 10;
        /**
         * 排队任务上限（评审拍板 10000）。
         */
        private int maxQueueSize = 10000;
        /**
         * 调度器线程名前缀。
         */
        private String threadNamePrefix = "gateway-blocking";
    }

    @Data
    public static class CredentialCache {
        /**
         * 是否启用验签凭据本地缓存；false 时 resolve 直查库（现状行为）。
         * 安全评审已于 2026-12-12 批复通过（validation/performance-optimization-20261210/
         * t3-credential-cache-security-review.md 第 6 节），默认值置 true 启用。
         */
        private boolean enabled = true;
        /**
         * 缓存 TTL 秒数（评审拍板 10s，吊销残余窗口封顶）。
         */
        private int ttlSeconds = 10;
        /**
         * 最大条目数（评审拍板 10000）。
         */
        private int maximumSize = 10000;
    }
}
