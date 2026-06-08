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
 * <p>
 * 在将运行时数据（如请求体、响应体）持久化到MongoDB前，对敏感字段（password、token、secret等）
 * 进行脱敏处理，并对超长数据进行截断保护，防止敏感信息泄露和存储体积膨胀。
 * <p>
 * 处理流程：JSON归一化 → 敏感字段掩码（******） → 字符串截断（上限64KB）
 *
 * @author zhouxinlei
 * @since 2026-03-24
 */
public final class RuntimeDataMasker {

    /** 运行数据body最大存储长度（64KB） */
    public static final int MAX_RUNTIME_BODY_LENGTH = 64 * 1024;
    /** 截断后的后缀标记 */
    public static final String TRUNCATED_SUFFIX = "...[truncated]";

    /** 敏感字段脱敏后的掩码值 */
    private static final String MASKED_VALUE = "******";
    /** 全局共享的Jackson ObjectMapper实例 */
    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    /** 敏感字段名集合（统一小写、去除下划线和连字符后匹配） */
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

    /**
     * 对数据进行完整的存储前处理：JSON归一化 → 敏感字段脱敏 → 截断保护
     * <p>
     * 将任意对象归一化后进行敏感字段掩码处理，并截断超长字符串，返回安全的存储字符串
     *
     * @param value 原始数据对象，可以是String、Map、List或任意可JSON序列化对象
     * @return 经过脱敏和截断处理后的安全字符串，可用于持久化存储
     */
    public static String sanitizeForStorage(Object value) {
        Object normalized = normalize(value);
        Object masked = mask(normalized);
        return truncate(toStorageString(masked));
    }

    /**
     * 对数据中的敏感字段进行脱敏掩码处理
     * <p>
     * 递归遍历Map和List结构，将匹配敏感字段名的值替换为"******"
     *
     * @param value 原始数据对象
     * @return 脱敏后的数据对象
     */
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
