package org.apollo.data.gateway.infrastructure.framework.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import io.micrometer.core.instrument.Timer;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureMetricsService;
import org.apollo.data.gateway.infrastructure.framework.signature.SignatureProperties;
import org.apollo.gateway.common.constant.GatewaySignatureConstant;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * V3 原始请求 body 缓存过滤器。
 * <p>签名必须覆盖客户端实际发送的字节，因此这里在 MVC 反序列化前缓存完整 body，
 * 并通过可重复读取的 request wrapper 交给后续 Servlet 处理。</p>
 *
 * @author zhouxinlei
 * @since 2026-09-05
 */
@Component
public class CachingRequestBodyFilter extends OncePerRequestFilter implements Ordered {

    private final SignatureProperties signatureProperties;

    private final SignatureMetricsService signatureMetricsService;

    /**
     * 创建 V3 原始 body 缓存过滤器。
     *
     * @param signatureProperties 签名配置
     * @param signatureMetricsService 签名指标服务
     */
    public CachingRequestBodyFilter(SignatureProperties signatureProperties,
                                    SignatureMetricsService signatureMetricsService) {
        this.signatureProperties = signatureProperties;
        this.signatureMetricsService = signatureMetricsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Timer.Sample bodyCacheTimer = signatureMetricsService.startTimer();
        Long contentLength = parseContentLength(request);
        if (contentLength != null && contentLength < 0) {
            signatureMetricsService.stopBodyCacheTimer(bodyCacheTimer, "invalid_length");
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid Content-Length");
            return;
        }
        long maxBodySize = signatureProperties.getMaxBodySize().toBytes();
        if (contentLength != null && contentLength > maxBodySize) {
            signatureMetricsService.stopBodyCacheTimer(bodyCacheTimer, "too_large");
            response.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "Request body too large");
            return;
        }

        byte[] bodyBytes;
        try {
            bodyBytes = readBody(request, maxBodySize);
        } catch (InvalidBodyException e) {
            signatureMetricsService.stopBodyCacheTimer(
                    bodyCacheTimer,
                    HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE == e.status() ? "too_large" : "invalid_length");
            response.sendError(e.status(), e.getMessage());
            return;
        } catch (IOException e) {
            signatureMetricsService.stopBodyCacheTimer(bodyCacheTimer, "read_error");
            throw e;
        }
        if (contentLength != null && contentLength != bodyBytes.length) {
            signatureMetricsService.stopBodyCacheTimer(bodyCacheTimer, "mismatch");
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Content-Length mismatch");
            return;
        }
        signatureMetricsService.stopBodyCacheTimer(bodyCacheTimer, "success");

        request.setAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY, bodyBytes);
        try {
            filterChain.doFilter(new CachedBodyRequest(request, bodyBytes), response);
        } finally {
            request.removeAttribute(GatewaySignatureConstant.GATEWAY_RAW_REQUEST_BODY);
        }
    }

    private Long parseContentLength(HttpServletRequest request) {
        String contentLength = request.getHeader("Content-Length");
        if (!StringUtils.hasText(contentLength)) {
            return null;
        }
        try {
            return Long.parseLong(contentLength.trim());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private byte[] readBody(HttpServletRequest request, long maxBodySize) throws IOException {
        List<byte[]> chunks = new ArrayList<>();
        long total = 0;
        try (InputStream inputStream = request.getInputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                total += read;
                if (total > maxBodySize) {
                    throw new InvalidBodyException(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE,
                            "Request body too large");
                }
                chunks.add(Arrays.copyOf(buffer, read));
            }
        }
        byte[] body = new byte[(int) total];
        int offset = 0;
        for (byte[] chunk : chunks) {
            System.arraycopy(chunk, 0, body, offset, chunk.length);
            offset += chunk.length;
        }
        return body;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path == null || !(path.startsWith("/openapi/V3/") || path.startsWith("/sms/"));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }

    /**
     * 让 MVC 可以重复读取同一份原始字节。
     */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] bodyBytes;

        private CachedBodyRequest(HttpServletRequest request, byte[] bodyBytes) {
            super(request);
            this.bodyBytes = bodyBytes;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(bodyBytes);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException("同步请求 body 不支持异步读取监听");
                }

                @Override
                public int read() {
                    return inputStream.read();
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            Charset charset = getCharacterEncoding() == null
                    ? Charset.defaultCharset()
                    : Charset.forName(getCharacterEncoding());
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }
    }

    private static final class InvalidBodyException extends RuntimeException {

        private final int status;

        private InvalidBodyException(int status, String message) {
            super(message);
            this.status = status;
        }

        private int status() {
            return status;
        }
    }
}
