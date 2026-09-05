package org.apollo.data.gateway.infrastructure.framework.filter;

import org.apollo.data.gateway.infrastructure.framework.chain.ApiFilterChain;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.ApplicationAPIData;
import org.apollo.data.gateway.infrastructure.framework.signature.RequestSignatureVerifyExecutor;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureAlgorithmFactory;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.data.gateway.infrastructure.framework.web.DefaultServerApiDataExchange;
import org.apollo.gateway.common.exception.DataGatewaySignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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

        StepVerifier.create(result)
                .expectError(DataGatewaySignatureException.class)
                .verify();
        assertThat(executor.verified).isTrue();
        verifyNoInteractions(chain);
    }

    @Test
    void filterOrderIsAfterApplicationAndBeforeDecrypt() {
        RequestSignatureVerifyApiFilter filter =
                new RequestSignatureVerifyApiFilter(new RecordingExecutor(true));

        assertThat(filter.getOrder())
                .isGreaterThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_APPLICATION_FILTER.getOrder())
                .isLessThan(org.apollo.data.gateway.infrastructure.framework.enums.SortedApiEnum.REQUEST_DATA_DECRYPT_FILTER.getOrder());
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

    private DefaultServerApiDataExchange exchange() {
        return exchange("/openapi/V3/pushData");
    }

    private DefaultServerApiDataExchange exchange(String uri) {
        DefaultServerApiDataExchange exchange = new DefaultServerApiDataExchange(
                null,
                MockServerHttpRequest.post(uri).build(),
                null);
        exchange.getAttributes().put(GatewayConstant.GATEWAY_SOURCE_APPLICATION_API_DATA, new ApplicationAPIData());
        return exchange;
    }

    private static final class RecordingExecutor extends RequestSignatureVerifyExecutor {

        private boolean verified;
        private final boolean valid;

        private RecordingExecutor(boolean valid) {
            super(new SignatureAlgorithmFactory(List.of()),
                    null,
                    null,
                    null,
                    Clock.systemUTC(),
                    new SignatureProperties(),
                    null,
                    null);
            this.valid = valid;
        }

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
