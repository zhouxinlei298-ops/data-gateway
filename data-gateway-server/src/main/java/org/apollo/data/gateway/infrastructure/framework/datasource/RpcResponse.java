package org.apollo.data.gateway.infrastructure.framework.datasource;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;

import java.util.Map;

/**
 * RPC response with both raw body and parsed JSON object data.
 */
public record RpcResponse(String rawBody, Map<String, Object> bodyMap) {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE = new TypeReference<>() {
    };

    public static RpcResponse fromRawBody(String rawBody) {
        try {
            return new RpcResponse(rawBody, OBJECT_MAPPER.readValue(rawBody, MAP_TYPE_REFERENCE));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("RPC响应JSON解析失败: " + e.getMessage(), e);
        }
    }
}
