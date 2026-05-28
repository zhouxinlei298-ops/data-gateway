package org.apollo.data.gateway.infrastructure.framework.utils;

import cn.hutool.core.convert.Convert;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * RequestBodyData 数据处理工具类
 * <p>
 * 提供统一的 RequestBodyData 类型判断、转换和解析方法，
 * 消除各 Filter/Executor/Processor 中重复的类型判断逻辑。
 *
 * @author zhouxinlei
 * @since 2026-04-18
 */
public class RequestBodyDataUtils {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE =
            new TypeReference<>() {
            };
    private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE_REFERENCE =
            new TypeReference<>() {
            };

    /**
     * 将 RequestBodyData 转换为字符串
     * <p>
     * 如果 bodyType 是 STRING 类型或 body 本身就是 String 实例，直接转换为字符串；
     * 否则转换为 JSON 字符串。
     *
     * @param bodyData 请求Body数据
     * @return 字符串格式的body数据，bodyData为null时返回null
     */
    public static String convertBodyToString(RequestBodyData bodyData) {
        if (bodyData == null) {
            return null;
        }
        Object body = bodyData.getBody();
        if (body instanceof String || bodyData.getBodyType().isString()) {
            return Convert.toStr(body);
        }
        return JsonUtils.getJson().toJson(body);
    }

    /**
     * 将 RequestBodyData 解析为 Map
     * <p>
     * 如果 bodyType 是 JSON 或 OBJECT 类型，将 body 解析为 Map；
     * 如果是 JSON_ARRAY 类型，返回数组第一个元素的 Map；
     * 其他类型返回空 Map。
     *
     * @param bodyData 请求Body数据
     * @return Map格式的body数据
     */
    public static Map<String, Object> convertBodyToMap(RequestBodyData bodyData) {
        if (bodyData == null || bodyData.getBody() == null) {
            return Collections.emptyMap();
        }

        Object body = bodyData.getBody();
        SchemaFieldTypeEnum bodyType = bodyData.getBodyType();

        if (bodyType.isJsonObject()) {
            return convertToMap(body);
        } else if (bodyType.isJsonArray()) {
            List<Map<String, Object>> mapList = convertToMapList(body);
            if (mapList != null && !mapList.isEmpty()) {
                return mapList.getFirst();
            }
        }
        return Collections.emptyMap();
    }

    /**
     * 判断 RequestBodyData 是否为字符串类型（bodyType 为 STRING 或 body 为 String 实例）
     *
     * @param bodyData 请求Body数据
     * @return true if STRING type or body is String instance
     */
    public static boolean isStringBody(RequestBodyData bodyData) {
        if (bodyData == null) {
            return false;
        }
        Object body = bodyData.getBody();
        return body instanceof String || (bodyData.getBodyType() != null && bodyData.getBodyType().isString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> convertToMap(Object body) {
        if (body instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        if (body instanceof String str) {
            try {
                return OBJECT_MAPPER.readValue(str, MAP_TYPE_REFERENCE);
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("请求体JSON对象解析失败: " + e.getMessage(), e);
            }
        }
        if (body instanceof JsonNode jsonNode) {
            return OBJECT_MAPPER.convertValue(jsonNode, MAP_TYPE_REFERENCE);
        }
        return OBJECT_MAPPER.convertValue(body, MAP_TYPE_REFERENCE);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> convertToMapList(Object body) {
        if (body instanceof List<?> list && list.stream().allMatch(Map.class::isInstance)) {
            return (List<Map<String, Object>>) list;
        }
        if (body instanceof String str) {
            try {
                return OBJECT_MAPPER.readValue(str, LIST_MAP_TYPE_REFERENCE);
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("请求体JSON数组解析失败: " + e.getMessage(), e);
            }
        }
        if (body instanceof JsonNode jsonNode) {
            return OBJECT_MAPPER.convertValue(jsonNode, LIST_MAP_TYPE_REFERENCE);
        }
        return OBJECT_MAPPER.convertValue(body, LIST_MAP_TYPE_REFERENCE);
    }
}
