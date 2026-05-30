package org.apollo.data.gateway.infrastructure.framework.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 运行数据写入前的脱敏和体积保护工具。
 */
public final class RuntimeDataMasker {

    public static final int MAX_RUNTIME_BODY_LENGTH = 64 * 1024;
    public static final String TRUNCATED_SUFFIX = "...[truncated]";

    private static final String MASKED_VALUE = "******";
    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password",
            "token",
            "accesstoken",
            "authorization",
            "secret",
            "appsecret",
            "idcard",
            "phone",
            "phonenumber",
            "mobile",
            "mobilephone"
    );

    private RuntimeDataMasker() {
    }

    public static String sanitizeForStorage(Object value) {
        Object normalized = normalize(value);
        Object masked = mask(normalized);
        return truncate(toStorageString(masked));
    }

    public static Object mask(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> masked = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                String keyText = String.valueOf(key);
                masked.put(keyText, isSensitiveKey(keyText) ? MASKED_VALUE : mask(item));
            });
            return masked;
        }
        if (value instanceof List<?> list) {
            List<Object> masked = new ArrayList<>(list.size());
            list.forEach(item -> masked.add(mask(item)));
            return masked;
        }
        return value;
    }

    private static Object normalize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return parseJsonIfPossible(str);
        }
        if (value instanceof Map<?, ?> || value instanceof List<?>) {
            return value;
        }
        return parseJsonIfPossible(JsonUtils.getJson().toJson(value));
    }

    private static Object parseJsonIfPossible(String value) {
        try {
            return OBJECT_MAPPER.readValue(value, Object.class);
        } catch (JsonProcessingException e) {
            return value;
        }
    }

    private static String toStorageString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String str) {
            return str;
        }
        return JsonUtils.getJson().toJson(value);
    }

    private static String truncate(String value) {
        if (value == null || value.length() <= MAX_RUNTIME_BODY_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_RUNTIME_BODY_LENGTH) + TRUNCATED_SUFFIX;
    }

    private static boolean isSensitiveKey(String key) {
        String normalizedKey = key.toLowerCase(Locale.ROOT)
                .replace("_", "")
                .replace("-", "");
        return SENSITIVE_KEYS.contains(normalizedKey);
    }
}
