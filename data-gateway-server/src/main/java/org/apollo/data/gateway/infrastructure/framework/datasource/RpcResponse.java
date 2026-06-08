package org.apollo.data.gateway.infrastructure.framework.datasource;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;

import java.util.Map;

/**
 * description: RPC响应结果封装，同时持有原始响应体字符串和解析后的JSON对象映射。
 * <p>
 * 通过 {@link #fromRawBody(String)} 工厂方法将原始JSON字符串一次性解析为 rawBody 与 bodyMap 两个视图，
 * 避免下游重复解析。
 *
 * @param rawBody 原始响应体字符串
 * @param bodyMap 解析后的JSON键值对映射
 * @author zhouxinlei
 * @since 2025-06-16
 */
public record RpcResponse(String rawBody, Map<String, Object> bodyMap) {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE = new TypeReference<>() {
    };

    /**
     * 从原始响应体字符串构造 RpcResponse 实例，同时将JSON解析为Map。
     *
     * @param rawBody 原始JSON格式响应体字符串
     * @return 包含原始字符串和解析后Map的 RpcResponse 实例
     * @throws IllegalArgumentException 当响应体JSON解析失败时抛出
     */
    public static RpcResponse fromRawBody(String rawBody) {
        try {
            return new RpcResponse(rawBody, OBJECT_MAPPER.readValue(rawBody, MAP_TYPE_REFERENCE));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("RPC响应JSON解析失败: " + e.getMessage(), e);
        }
    }
}
