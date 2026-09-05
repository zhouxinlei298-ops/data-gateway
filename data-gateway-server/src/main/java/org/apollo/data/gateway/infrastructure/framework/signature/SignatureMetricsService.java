package org.apollo.data.gateway.infrastructure.framework.signature;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * V3 请求签名链路指标服务。
 * <p>指标只使用固定枚举值作为标签，避免 appId、nonce、body 或密钥进入观测系统。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Service
public class SignatureMetricsService {

    private static final String METRIC_PREFIX = "data_gateway_signature";

    private final MeterRegistry meterRegistry;

    @Autowired
    public SignatureMetricsService(@Autowired(required = false) MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 开始计时；无监控注册中心时返回空样本。
     *
     * @return Micrometer计时样本
     */
    public Timer.Sample startTimer() {
        return meterRegistry == null ? null : Timer.start(meterRegistry);
    }

    /**
     * 记录原始 body 缓存耗时。
     *
     * @param sample   计时样本
     * @param outcome success / too_large / invalid_length / mismatch / read_error
     */
    public void stopBodyCacheTimer(Timer.Sample sample, String outcome) {
        stopTimer(sample, "body_cache_duration", outcome);
    }

    /**
     * 记录完整 body 摘要校验耗时。
     *
     * @param sample   计时样本
     * @param outcome success / mismatch / error
     */
    public void stopDigestTimer(Timer.Sample sample, String outcome) {
        stopTimer(sample, "digest_duration", outcome);
    }

    /**
     * 记录 HMAC 签名验证耗时。
     *
     * @param sample   计时样本
     * @param outcome success / mismatch / error
     */
    public void stopSignatureTimer(Timer.Sample sample, String outcome) {
        stopTimer(sample, "signature_duration", outcome);
    }

    /**
     * 记录 Redis nonce 原子写入耗时。
     *
     * @param sample   计时样本
     * @param outcome acquired / replayed / error
     */
    public void stopNonceTimer(Timer.Sample sample, String outcome) {
        stopTimer(sample, "nonce_duration", outcome);
    }

    /**
     * 记录整体验签流程耗时。
     *
     * @param sample   计时样本
     * @param outcome success / skipped / failed / error
     */
    public void stopVerifyTimer(Timer.Sample sample, String outcome) {
        stopTimer(sample, "verify_duration", outcome);
    }

    /**
     * 记录签名失败原因分布；错误码为固定枚举，标签基数可控。
     *
     * @param errorCode 签名失败原因码
     */
    public void recordFailure(DataGatewaySignatureException.ErrorCode errorCode) {
        if (meterRegistry == null || errorCode == null) {
            return;
        }
        Counter.builder(METRIC_PREFIX + "_failures_total")
                .tags(Tags.of("reason", errorCode.name().toLowerCase()))
                .register(meterRegistry)
                .increment();
    }

    /**
     * 记录验签组件内部异常；不把异常类名或消息作为标签，避免泄露实现细节。
     */
    public void recordInternalFailure() {
        if (meterRegistry == null) {
            return;
        }
        Counter.builder(METRIC_PREFIX + "_failures_total")
                .tags(Tags.of("reason", "internal_error"))
                .register(meterRegistry)
                .increment();
    }

    private void stopTimer(Timer.Sample sample, String name, String outcome) {
        if (sample == null || meterRegistry == null) {
            return;
        }
        sample.stop(Timer.builder(METRIC_PREFIX + "_" + name)
                .tags(Tags.of("outcome", outcome))
                .register(meterRegistry));
    }
}
