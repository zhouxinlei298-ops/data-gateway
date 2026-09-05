package org.apollo.open.docking.client.security;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * V3 固定 canonical request 构造器。
 */
public class CanonicalRequestBuilder {

    /**
     * 按协议固定顺序构造 UTF-8 canonical request。
     *
     * @param appId 应用标识
     * @param method HTTP 方法
     * @param uri 完整请求地址
     * @param contentType 实际发送的 Content-Type
     * @param contentDigest 实际发送的 Content-Digest
     * @param timestamp 毫秒时间戳
     * @param nonce 防重放随机数
     * @param keyVersion 密钥版本
     * @param algorithm 签名算法
     * @return canonical request
     */
    public String build(String appId,
                        String method,
                        URI uri,
                        String contentType,
                        String contentDigest,
                        String timestamp,
                        String nonce,
                        String keyVersion,
                        String algorithm) {
        return String.join("\n",
                escape(appId),
                method == null ? "" : method.toUpperCase(Locale.ROOT),
                uri == null ? "" : uri.getRawPath() + buildCanonicalQuery(uri.getRawQuery()),
                escape(contentType),
                escape(contentDigest),
                escape(timestamp),
                escape(nonce),
                escape(keyVersion),
                escape(algorithm));
    }

    private String buildCanonicalQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return "";
        }
        List<String[]> pairs = new ArrayList<>();
        String[] tokens = rawQuery.split("&", -1);
        for (String token : tokens) {
            int separator = token.indexOf('=');
            String rawName = separator >= 0 ? token.substring(0, separator) : token;
            String rawValue = separator >= 0 ? token.substring(separator + 1) : "";
            pairs.add(new String[]{
                    percentEncode(decodePercent(rawName)),
                    percentEncode(decodePercent(rawValue))});
        }
        pairs.sort(Comparator.<String[], String>comparing(pair -> pair[0])
                .thenComparing(pair -> pair[1]));
        StringBuilder query = new StringBuilder("?");
        for (int i = 0; i < pairs.size(); i++) {
            if (i > 0) {
                query.append('&');
            }
            query.append(pairs.get(i)[0]).append('=').append(pairs.get(i)[1]);
        }
        return query.toString();
    }

    private String decodePercent(String value) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == '%') {
                if (i + 2 >= value.length()) {
                    throw new IllegalArgumentException("Invalid percent encoding");
                }
                int high = Character.digit(value.charAt(++i), 16);
                int low = Character.digit(value.charAt(++i), 16);
                if (high < 0 || low < 0) {
                    throw new IllegalArgumentException("Invalid percent encoding");
                }
                bytes.write((high << 4) | low);
            } else if (current <= 127) {
                bytes.write(current);
            } else {
                throw new IllegalArgumentException("URI query contains non-ASCII characters");
            }
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }

    private String percentEncode(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        StringBuilder encoded = new StringBuilder();
        for (byte item : bytes) {
            int current = item & 0xff;
            if (isUnreserved(current)) {
                encoded.append((char) current);
            } else {
                encoded.append('%').append(String.format("%02X", new Object[]{Integer.valueOf(current)}));
            }
        }
        return encoded.toString();
    }

    private boolean isUnreserved(int current) {
        return (current >= 'A' && current <= 'Z')
                || (current >= 'a' && current <= 'z')
                || (current >= '0' && current <= '9')
                || current == '-' || current == '.' || current == '_' || current == '~';
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
