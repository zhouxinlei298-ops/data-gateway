package org.apollo.data.gateway.infrastructure.framework.filter;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.Test;
import org.apollo.data.gateway.infrastructure.framework.constant.OpenApiPathConstant;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureMetricsService;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.apollo.data.gateway.infrastructure.framework.web.ServletServerHttpRequestAdapter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.util.unit.DataSize;

import java.io.BufferedReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CachingRequestBodyFilterTest {

    private final SignatureMetricsService signatureMetricsService = mock(SignatureMetricsService.class);

    @Test
    void cachesRawBodyAndAllowsMvcAndSignatureAdapterToReadIt() throws Exception {
        byte[] body = "{\"code\":\"code\",\"param\":\"中文\"}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest request = v3Request(body);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<byte[]> capturedBody = new AtomicReference<>();
        AtomicReference<ServletRequest> dispatchedRequest = new AtomicReference<>();

        CachingRequestBodyFilter filter = new CachingRequestBodyFilter(properties(1024), signatureMetricsService);
        filter.doFilter(request, response, (currentRequest, currentResponse) -> {
            dispatchedRequest.set(currentRequest);
            capturedBody.set((byte[]) currentRequest.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY));
            try (BufferedReader reader = currentRequest.getReader()) {
                assertThat(reader.readLine()).isEqualTo(new String(body, StandardCharsets.UTF_8));
            }
            try (InputStream inputStream = currentRequest.getInputStream()) {
                assertThat(inputStream.readAllBytes()).isEqualTo(body);
            }
            ServletServerHttpRequestAdapter adapter = new ServletServerHttpRequestAdapter(
                    (jakarta.servlet.http.HttpServletRequest) currentRequest);
            assertThat(adapter.getAttributes().get(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY))
                    .isEqualTo(body);
        });

        assertThat(capturedBody.get()).isEqualTo(body);
        assertThat(dispatchedRequest.get()).isNotSameAs(request);
        assertThat(request.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY)).isNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void legacyOpenApiEndpointsAreNotWrapped() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", OpenApiPathConstant.EXCHANGE_DATA_V2_PATH);
        request.setServletPath(OpenApiPathConstant.EXCHANGE_DATA_V2_PATH);
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<ServletRequest> dispatchedRequest = new AtomicReference<>();

        CachingRequestBodyFilter filter = new CachingRequestBodyFilter(properties(1024), signatureMetricsService);
        filter.doFilter(request, response, (currentRequest, currentResponse) ->
                dispatchedRequest.set(currentRequest));

        assertThat(dispatchedRequest.get()).isSameAs(request);
        assertThat(request.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY)).isNull();
    }

    @Test
    void cachesSignedSmsBodiesBeforeSignatureFilter() throws Exception {
        byte[] body = "{\"phones\":[\"13800138000\"]}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/sms/sendMessage");
        request.setServletPath("/sms/sendMessage");
        request.setContent(body);
        request.setContentType("application/json");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<byte[]> capturedBody = new AtomicReference<>();

        CachingRequestBodyFilter filter = new CachingRequestBodyFilter(properties(1024), signatureMetricsService);
        filter.doFilter(request, response, (currentRequest, currentResponse) ->
                capturedBody.set((byte[]) currentRequest.getAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY)));

        assertThat(capturedBody.get()).isEqualTo(body);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void oversizedBodyIsRejectedBeforeRedisOrBusinessHandling() throws Exception {
        MockHttpServletRequest request = v3Request("12345".getBytes(StandardCharsets.UTF_8));
        request.removeHeader("Content-Length");
        MockHttpServletResponse response = new MockHttpServletResponse();

        CachingRequestBodyFilter filter = new CachingRequestBodyFilter(properties(4), signatureMetricsService);
        filter.doFilter(request, response, (currentRequest, currentResponse) -> {
            throw new AssertionError("超限请求不应进入后续链路");
        });

        assertThat(response.getStatus()).isEqualTo(413);
        verify(signatureMetricsService).stopBodyCacheTimer(isNull(), eq("too_large"));
    }

    @Test
    void contentLengthMismatchIsRejected() throws Exception {
        MockHttpServletRequest request = v3Request("1234".getBytes(StandardCharsets.UTF_8));
        request.addHeader("Content-Length", "3");
        MockHttpServletResponse response = new MockHttpServletResponse();

        CachingRequestBodyFilter filter = new CachingRequestBodyFilter(properties(1024), signatureMetricsService);
        filter.doFilter(request, response, (currentRequest, currentResponse) -> {
            throw new AssertionError("长度不一致请求不应进入后续链路");
        });

        assertThat(response.getStatus()).isEqualTo(400);
    }

    private MockHttpServletRequest v3Request(byte[] body) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/openapi/V3/exchangeData");
        request.setServletPath("/openapi/V3/exchangeData");
        request.setContent(body);
        request.setContentType("application/json");
        return request;
    }

    private SignatureProperties properties(long bytes) {
        SignatureProperties properties = new SignatureProperties();
        properties.setMaxBodySize(DataSize.ofBytes(bytes));
        return properties;
    }
}
