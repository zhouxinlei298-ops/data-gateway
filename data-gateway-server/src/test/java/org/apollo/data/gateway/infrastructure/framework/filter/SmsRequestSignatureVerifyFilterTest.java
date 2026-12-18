package org.apollo.data.gateway.infrastructure.framework.filter;

import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;

import com.github.sparkzxl.signature.core.NonceStore;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 短信租户签名过滤器入口测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsRequestSignatureVerifyFilterTest {

    private final TenantSignatureRepository repository = mock(TenantSignatureRepository.class);

    private final RecordingExecutor executor = new RecordingExecutor();

    private final SmsRequestSignatureVerifyFilter filter = new SmsRequestSignatureVerifyFilter(repository, executor);

    @Test
    void verifiesEnabledTenantSignature() throws Exception {
        when(repository.getByTenantId("tenant-a")).thenReturn(enabledSignature());

        filter.doFilter(request("tenant-a"), new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isTrue();
        assertThat(executor.verifiedTenantId).isEqualTo("tenant-a");
    }

    @Test
    void allowsUnsignedRequestWhenTenantIsNotRegistered() throws Exception {
        when(repository.getByTenantId("tenant-a")).thenReturn(null);

        filter.doFilter(request("tenant-a"), new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isFalse();
    }

    @Test
    void rejectsDisabledTenantSignature() {
        TenantSignature signature = enabledSignature().setStatus(false);
        when(repository.getByTenantId("tenant-a")).thenReturn(signature);

        assertThatThrownBy(() -> filter.doFilter(request("tenant-a"), new MockHttpServletResponse(),
                (currentRequest, currentResponse) -> {
                }))
            .isInstanceOf(DataGatewaySignatureException.class);
        assertThat(executor.verified).isFalse();
    }

    @Test
    void rejectsDeletedTenantSignature() {
        TenantSignature signature = enabledSignature().setIsDelete(true);
        when(repository.getByTenantId("tenant-a")).thenReturn(signature);

        assertThatThrownBy(() -> filter.doFilter(request("tenant-a"), new MockHttpServletResponse(),
                (currentRequest, currentResponse) -> {
                }))
            .isInstanceOf(DataGatewaySignatureException.class);
        assertThat(executor.verified).isFalse();
    }

    @Test
    void skipsMissingTenantIdentityForHistoricalIntegration() throws Exception {
        AtomicInteger downstreamCalls = new AtomicInteger();
        filter.doFilter(request(null), new MockHttpServletResponse(),
                (currentRequest, currentResponse) -> downstreamCalls.incrementAndGet());
        assertThat(downstreamCalls).hasValue(1);
        verifyNoInteractions(repository);
    }

    @Test
    void runsAfterRawBodyCacheFilter() {
        assertThat(filter.getOrder())
            .isGreaterThan(new CachingRequestBodyFilter(new SignatureProperties(), null).getOrder());
    }

    @Test
    void ignoresNonSmsPathEvenWhenTenantIdIsPresent() throws Exception {
        MockHttpServletRequest request = request("tenant-a");
        request.setRequestURI("/openapi/V3/exchangeData");
        request.setServletPath("/openapi/V3/exchangeData");

        filter.doFilter(request, new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isFalse();
        verifyNoInteractions(repository);
    }

    private MockHttpServletRequest request(String tenantId) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/sms/sendMessage");
        request.setServletPath("/sms/sendMessage");
        if (tenantId != null) {
            request.addHeader("X-Data-Gateway-Tenant-Id", tenantId);
        }
        request.setContent("{}".getBytes());
        return request;
    }

    private TenantSignature enabledSignature() {
        return new TenantSignature()
                .setTenantId("tenant-a")
                .setAccessKeyId("tenant-a-key")
                .setAccessKeySecret("0123456789abcdef0123456789abcdef")
                .setSignAlgorithm("SPARK1-HMAC-SHA256")
                .setKeyVersion(1)
                .setStatus(true)
                .setIsDelete(false);
    }

    /**
     * 记录租户验签调用的测试执行器。
     */
    private static final class RecordingExecutor extends RequestSignatureVerifyExecutor {

        private boolean verified;

        private String verifiedTenantId;

        private RecordingExecutor() {
            // T3 骨架:注入关闭态重验支撑(isEnabled=false → 失败直接抛原异常,行为与现状一致)
            super((NonceStore) null, Clock.systemUTC(), new SignatureProperties(), null, null,
                    new org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport(
                            new org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache(
                                    new org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties())));
        }

        @Override
        public void verifyTenant(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData) {
            verified = true;
            verifiedTenantId = applicationApiData.getApplicationData().getAppId();
            if (!"SPARK1-HMAC-SHA256".equals(applicationApiData.getApplicationData().getSignAlgorithm())) {
                throw new DataGatewaySignatureException(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
            }
        }

    }

}
