package org.apollo.data.gateway.infrastructure.framework.utils;

import com.github.sparkzxl.core.util.StrPool;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 服务端HTTP请求工具类。
 * <p>
 * 提供从ServerHttpRequest中提取客户端IP地址和请求头的通用方法，
 * 支持多层代理环境下的真实IP获取（X-Forwarded-For等代理头解析）。
 *
 * @author zhouxinlei
 * @since 2025-06-11
 */
public final class ServerRequestUtils {

    /**
     * 代理相关的IP地址请求头列表，按优先级排序
     */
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

    /**
     * 从ServerHttpRequest中获取客户端真实IP地址
     * <p>
     * 依次检查代理头（X-Forwarded-For等），取第一个有效的非unknown IP；
     * 如果所有代理头均无效，则回退到remoteAddress
     *
     * @param request ServerHttpRequest请求对象
     * @return 客户端IP地址字符串；request为null时返回null
     */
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

    /**
     * 从ServerHttpRequest中提取所有请求头为Map
     * <p>
     * 将多值请求头用逗号连接为单个字符串
     *
     * @param request ServerHttpRequest请求对象
     * @return 请求头Map（key=头部名称，value=头部值）；request为null时返回空Map
     */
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
