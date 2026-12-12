package org.apollo.data.gateway.infrastructure.framework.filter;

import java.net.URI;
import java.time.Clock;

import com.github.sparkzxl.signature.core.NonceStore;
import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * V3 请求验签过滤器测试，验证调用链及异常传播。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 */
class RequestSignatureVerifyApiFilterTest {

    @Test
    void validSignatureContinuesFilterChain() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange();
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        Mono<Object> result = filter.filter(exchange, chain);

        StepVerifier.create(result).expectComplete().verify();
        assertThat(executor.verified).isTrue();
        verify(chain).filter(exchange);
    }

    @Test
    void signatureFailureInterruptsFilterChainBeforeDecrypt() {
        RecordingExecutor executor = new RecordingExecutor(false);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        ApiFilterChain chain = mock(ApiFilterChain.class);

        Mono<Object> result = filter.filter(exchange(), chain);

        StepVerifier.create(result).expectError(DataGatewaySignatureException.class).verify();
        assertThat(executor.verified).isTrue();
        verifyNoInteractions(chain);
    }

    @Test
    void filterOrderIsAfterApplicationAndBeforeDecrypt() {
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(new RecordingExecutor(true));

        assertThat(filter.getOrder())
            .isGreaterThan(
                    org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_APPLICATION_FILTER
                        .getOrder())
            .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER
                .getOrder());
    }

    /**
     * 验证旧协议请求不会因为应用存在签名配置而被要求提供 V3 Header。
     */
    @Test
    void skipsLegacyPushEndpointsEvenWhenSignatureConfigurationExists() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange("/openapi/V2/pushData");
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).expectComplete().verify();

        assertThat(executor.verified).isFalse();
        verify(chain).filter(exchange);
    }

    /**
     * 验证 matrix 路径参数不能改变 MVC 路由路径后绕过 V3 验签。
     */
    @Test
    void matrixPathCannotBypassV3Verification() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange("/openapi/V3/pushData;x=1");
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).expectComplete().verify();

        assertThat(executor.verified).isTrue();
        verify(chain).filter(exchange);
    }

    /**
     * 验证编码 slash 会被路由层解码，不能绕过 V3 验签。
     */
    @Test
    void encodedSlashPathCannotBypassV3Verification() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange(
                URI.create("http://127.0.0.1/openapi%2FV3%2FpushData"));
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).expectComplete().verify();

        assertThat(executor.verified).isTrue();
        verify(chain).filter(exchange);
    }

    /**
     * 验证 V4 数据交换端点同样需要签名校验。
     */
    @Test
    void exchangeDataPathRequiresSignatureVerification() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange("/openapi/V4/exchangeData");
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).expectComplete().verify();

        assertThat(executor.verified).isTrue();
        verify(chain).filter(exchange);
    }

    /**
     * 验证 matrix 路径参数不能绕过 V4 数据交换验签。
     */
    @Test
    void matrixPathCannotBypassV4Verification() {
        RecordingExecutor executor = new RecordingExecutor(true);
        RequestSignatureVerifyApiFilter filter = new RequestSignatureVerifyApiFilter(executor);
        DefaultServerApiDataExchange exchange = exchange("/openapi/V4/exchangeData;x=1");
        ApiFilterChain chain = mock(ApiFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).expectComplete().verify();

        assertThat(executor.verified).isTrue();
        verify(chain).filter(exchange);
    }

    private DefaultServerApiDataExchange exchange() {
        return exchange("/openapi/V3/pushData");
    }

    private DefaultServerApiDataExchange exchange(String uri) {
        return exchange(URI.create(uri));
    }

    private DefaultServerApiDataExchange exchange(URI uri) {
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(null,
                MockServerHttpRequest.method(HttpMethod.POST, uri).build(), null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, new ApplicationAPIData());
        return exchange;
    }

    /**
     * 记录验签调用参数的测试替身。
     *
     * @author zhouxinlei
     * @since 2026-10-20
     */
    private static final class RecordingExecutor extends RequestSignatureVerifyExecutor {

        private boolean verified;

        private final boolean valid;

        private RecordingExecutor(boolean valid) {
            // T3 骨架:注入关闭态重验支撑(isEnabled=false → 失败直接抛原异常,行为与现状一致)
            super((NonceStore) null, Clock.systemUTC(), new SignatureProperties(), null, null,
                    new org.apollo.data.gateway.infrastructure.framework.cache.CredentialReverifySupport(
                            new org.apollo.data.gateway.infrastructure.framework.cache.SignatureCredentialCache(
                                    new org.apollo.data.gateway.infrastructure.framework.cache.GatewayPerformanceProperties())));
            this.valid = valid;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void verify(org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange exchange,
                ApplicationAPIData applicationApiData) {
            verified = true;
            if (!valid) {
                throw new DataGatewaySignatureException(DataGatewaySignatureException.ErrorCode.SIGNATURE_INVALID);
            }
        }

    }

}
