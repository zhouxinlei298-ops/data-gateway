package org.apollo.data.gateway.infrastructure.framework.signature;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * V3 签名指标服务测试。
 */
class SignatureMetricsServiceTest {

    /**
     * 验证签名链路输出低基数指标，供 Prometheus 灰度观察使用。
     */
    @Test
    void recordsSignatureStageMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        SignatureMetricsService service = new SignatureMetricsService(registry);

        service.stopBodyCacheTimer(service.startTimer(), "success");
        service.stopDigestTimer(service.startTimer(), "success");
        service.stopSignatureTimer(service.startTimer(), "success");
        service.stopNonceTimer(service.startTimer(), "acquired");
        service.stopVerifyTimer(service.startTimer(), "success");
        service.recordFailure(DataGatewaySignatureException.ErrorCode.SIGNATURE_REPLAYED);

        assertThat(registry.get("data_gateway_signature_body_cache_duration").timer().count()).isEqualTo(1);
        assertThat(registry.get("data_gateway_signature_digest_duration").timer().count()).isEqualTo(1);
        assertThat(registry.get("data_gateway_signature_signature_duration").timer().count()).isEqualTo(1);
        assertThat(registry.get("data_gateway_signature_nonce_duration").timer().count()).isEqualTo(1);
        assertThat(registry.get("data_gateway_signature_verify_duration").timer().count()).isEqualTo(1);
        assertThat(registry.get("data_gateway_signature_failures_total").counter().count()).isEqualTo(1);
    }

    /**
     * 验证无监控注册中心时链路不因埋点失败。
     */
    @Test
    void toleratesAbsentRegistry() {
        SignatureMetricsService service = new SignatureMetricsService(null);

        service.stopVerifyTimer(service.startTimer(), "success");
        service.recordFailure(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
        service.recordInternalFailure();
    }
}
