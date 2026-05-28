package org.apollo.data.gateway.infrastructure.framework.utils;

import com.github.sparkzxl.core.util.StrPool;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ServerRequestUtils {

    private static final List<String> IP_HEADERS = List.of(
            "X-Forwarded-For",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_CLIENT_IP",
            "HTTP_X_FORWARDED_FOR",
            "X-Real-IP"
    );

    private ServerRequestUtils() {
    }

    public static String getClientIp(ServerHttpRequest request) {
        if (request == null) {
            return null;
        }
        for (String headerName : IP_HEADERS) {
            String ip = request.getHeaders().getFirst(headerName);
            if (!isInvalidIp(ip)) {
                return firstForwardedIp(ip);
            }
        }
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        return remoteAddress == null ? null : remoteAddress.getAddress().getHostAddress();
    }

    public static Map<String, String> extractHeaders(ServerHttpRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        if (request == null) {
            return headers;
        }
        HttpHeaders httpHeaders = request.getHeaders();
        httpHeaders.forEach((name, values) -> headers.put(name, String.join(",", values)));
        return headers;
    }

    private static String firstForwardedIp(String ip) {
        if (ip != null && ip.length() > 15) {
            return java.util.Arrays.stream(ip.split(","))
                    .map(String::trim)
                    .filter(value -> !StrPool.UNKNOWN.equalsIgnoreCase(value))
                    .findFirst()
                    .orElse(ip);
        }
        return ip;
    }

    private static boolean isInvalidIp(String ip) {
        return StringUtils.isBlank(ip) || StrPool.UNKNOWN.equalsIgnoreCase(ip);
    }
}
