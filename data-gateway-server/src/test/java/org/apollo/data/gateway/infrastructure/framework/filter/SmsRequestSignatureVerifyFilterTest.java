package org.apollo.data.gateway.infrastructure.framework.filter;

import java.io.IOException;
import java.time.Clock;

import com.github.sparkzxl.signature.core.NonceStore;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.gateway.common.entity.ApplicationData;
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
 * 短信签名过滤器入口路由测试。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class SmsRequestSignatureVerifyFilterTest {

    private final ApplicationRepository applicationRepository = mock(ApplicationRepository.class);

    private final RecordingExecutor executor = new RecordingExecutor();

    private final SmsRequestSignatureVerifyFilter filter =
            new SmsRequestSignatureVerifyFilter(applicationRepository, executor);

    @Test
    void verifiesConfiguredSignatureApplication() throws Exception {
        ApplicationData applicationData = new ApplicationData()
                .setAppId("signed-app")
                .setSignAlgorithm("SPARK1-HMAC-SHA256")
                .setAppKey("signed-key")
                .setAppSecret("0123456789abcdef0123456789abcdef")
                .setKeyVersion(1);
        when(applicationRepository.getApplicationDataByAppId("signed-app")).thenReturn(applicationData);

        filter.doFilter(request(), new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isTrue();
        assertThat(executor.verifiedAppId).isEqualTo("signed-app");
    }

    @Test
    void skipsLegacyUnsignedApplication() throws Exception {
        when(applicationRepository.getApplicationDataByAppId("legacy-app"))
            .thenReturn(new ApplicationData().setAppId("legacy-app"));

        filter.doFilter(request(), new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isFalse();
    }

    @Test
    void propagatesSignatureFailureBeforeController() {
        ApplicationData applicationData = new ApplicationData()
                .setAppId("signed-app")
                .setSignAlgorithm("INVALID");
        when(applicationRepository.getApplicationDataByAppId("signed-app")).thenReturn(applicationData);

        assertThatThrownBy(() -> filter.doFilter(request(), new MockHttpServletResponse(),
                (currentRequest, currentResponse) -> {
                    throw new IllegalStateException("controller must not run");
                }))
            .isInstanceOf(DataGatewaySignatureException.class);
        assertThat(executor.verified).isTrue();
    }

    @Test
    void runsAfterRawBodyCacheFilter() {
        assertThat(filter.getOrder())
            .isGreaterThan(new CachingRequestBodyFilter(new SignatureProperties(), null).getOrder());
    }

    @Test
    void ignoresNonSmsPathEvenWhenAppIdIsPresent() throws Exception {
        MockHttpServletRequest request = request();
        request.setRequestURI("/openapi/V3/pushData");
        request.setServletPath("/openapi/V3/pushData");

        filter.doFilter(request, new MockHttpServletResponse(), (currentRequest, currentResponse) -> {
        });

        assertThat(executor.verified).isFalse();
        verifyNoInteractions(applicationRepository);
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/sms/sendMessage");
        request.setServletPath("/sms/sendMessage");
        request.addHeader("appId", "signed-app");
        request.setContent("{}".getBytes());
        return request;
    }

    /**
     * 记录验签调用的测试执行器。
     */
    private static final class RecordingExecutor extends RequestSignatureVerifyExecutor {

        private boolean verified;

        private String verifiedAppId;

        private RecordingExecutor() {
            super((NonceStore) null, Clock.systemUTC(), new SignatureProperties(), null);
        }

        @Override
        public void verify(org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange exchange,
                ApplicationAPIData applicationApiData) {
            verified = true;
            verifiedAppId = applicationApiData.getApplicationData().getAppId();
            if (!"SPARK1-HMAC-SHA256".equals(applicationApiData.getApplicationData().getSignAlgorithm())) {
                throw new DataGatewaySignatureException(DataGatewaySignatureException.ErrorCode.KEY_INVALID);
            }
        }

    }

}
