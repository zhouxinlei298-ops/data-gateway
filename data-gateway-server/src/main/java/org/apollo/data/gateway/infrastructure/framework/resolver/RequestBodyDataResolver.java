package org.apollo.data.gateway.infrastructure.framework.resolver;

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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * RequestBodyData 数据解析器。
 * <p>
 * 提供统一的 RequestBodyData 创建、归一化、类型判断和转换方法，
 * 消除各 Filter/Executor/Processor 中重复的类型判断逻辑。
 * <p>
 * 核心能力：
 * <ul>
 *   <li>创建和归一化RequestBodyData对象</li>
 *   <li>根据声明类型和运行时推断类型解析Body形态（SCALAR/OBJECT/ARRAY）</li>
 *   <li>将Body转换为字符串、Map或Map列表</li>
 *   <li>支持JSON字符串自动反序列化归一化</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2026-04-18
 */
public class RequestBodyDataResolver {

    /**
     * 全局共享的Jackson ObjectMapper实例
     */
    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;
    /**
     * Map类型的JSON反序列化TypeReference
     */
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE =
            new TypeReference<>() {
            };
    /**
     * Map列表类型的JSON反序列化TypeReference
     */
    private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE_REFERENCE =
            new TypeReference<>() {
            };
    /**
     * SchemaFieldTypeEnum到BodyTypeHandler的映射注册表
     */
    private static final Map<SchemaFieldTypeEnum, BodyTypeHandler> BODY_TYPE_HANDLERS = new EnumMap<>(SchemaFieldTypeEnum.class);

    static {
        register(SchemaFieldTypeEnum.JSON, BodyTypeHandler.object());
        register(SchemaFieldTypeEnum.OBJECT, BodyTypeHandler.object());
        register(SchemaFieldTypeEnum.JSON_ARRAY, BodyTypeHandler.array());
        register(SchemaFieldTypeEnum.ARRAY, BodyTypeHandler.array());
        register(SchemaFieldTypeEnum.STRING, BodyTypeHandler.scalar().allowStructuredInference());
        register(SchemaFieldTypeEnum.NUMBER, BodyTypeHandler.scalar());
        register(SchemaFieldTypeEnum.DECIMAL, BodyTypeHandler.scalar());
        register(SchemaFieldTypeEnum.BOOLEAN, BodyTypeHandler.scalar());
    }

    /**
     * 创建RequestBodyData实例
     *
     * @param body     请求体内容对象
     * @param bodyType 请求体类型枚举
     * @return 新建的RequestBodyData对象
     */
    public static RequestBodyData of(Object body, SchemaFieldTypeEnum bodyType) {
        RequestBodyData bodyData = new RequestBodyData();
        bodyData.setBody(body);
        bodyData.setBodyType(bodyType);
        return bodyData;
    }

    private static void register(SchemaFieldTypeEnum type, BodyTypeHandler handler) {
        BODY_TYPE_HANDLERS.put(type, handler.withType(type));
    }

    /**
     * 归一化已有的RequestBodyData对象
     * <p>
     * 对body进行反序列化归一化，并重新推断bodyType
     *
     * @param bodyData 原始RequestBodyData对象
     * @return 归一化后的RequestBodyData对象；入参为null时返回null
     */
    public static RequestBodyData normalizeBody(RequestBodyData bodyData) {
        if (bodyData == null) {
            return null;
        }
        return normalizeBody(bodyData.getBody(), bodyData.getBodyType());
    }

    /**
     * 归一化Body对象并推断类型
     * <p>
     * 如果body是String类型，尝试反序列化为JSON对象/数组；然后根据运行时类型推断bodyType
     *
     * @param body         原始body对象
     * @param fallbackType 推断失败时的兜底类型
     * @return 归一化后的RequestBodyData对象
     */
    public static RequestBodyData normalizeBody(Object body, SchemaFieldTypeEnum fallbackType) {
        Object normalizedBody = normalizeBodyValue(body);
        return of(normalizedBody, inferBodyType(normalizedBody, fallbackType));
    }

    /**
     * 统一解析 RequestBodyData 的声明类型、运行时推断类型和最终处理形态。
     * <p>
     * 后续新增 SchemaFieldTypeEnum 时，优先扩展 BODY_TYPE_HANDLERS 的映射，
     * 避免在 Filter/Executor 中散落类型判断。
     *
     * @param bodyData 请求Body数据
     * @return 请求体解析结果
     */
    public static BodyResolution resolveBody(RequestBodyData bodyData) {
        if (bodyData == null) {
            return BodyResolution.empty();
        }
        SchemaFieldTypeEnum declaredType = bodyData.getBodyType();
        SchemaFieldTypeEnum inferredType = inferBodyType(bodyData.getBody(), null);
        BodyTypeHandler declaredHandler = BODY_TYPE_HANDLERS.get(declaredType);
        BodyTypeHandler inferredHandler = BODY_TYPE_HANDLERS.get(inferredType);
        BodyTypeHandler effectiveHandler = selectEffectiveHandler(declaredHandler, inferredHandler);
        SchemaFieldTypeEnum effectiveType = effectiveHandler != null ? effectiveHandler.type() : null;
        BodyShape shape = effectiveHandler != null ? effectiveHandler.shape() : BodyShape.UNKNOWN;
        return new BodyResolution(bodyData.getBody(), declaredType, inferredType, effectiveType, shape);
    }

    /**
     * 将 RequestBodyData 转换为字符串
     * <p>
     * 优先根据 bodyType 决定字符串化方式：STRING 保持原始字符串语义；
     * JSON、OBJECT、JSON_ARRAY 等结构化类型输出 JSON 字符串；
     * bodyType 缺失时再根据运行时类型兜底。
     *
     * @param bodyData 请求Body数据
     * @return 字符串格式的body数据，bodyData为null时返回null
     */
    public static String convertBodyToString(RequestBodyData bodyData) {
        if (bodyData == null) {
            return null;
        }
        Object body = bodyData.getBody();
        BodyResolution resolution = resolveBody(bodyData);

        if (resolution.declaredType() == null) {
            if (body instanceof String) {
                return Convert.toStr(body);
            }
            return JsonUtils.getJson().toJson(body);
        }
        if (resolution.isScalar()) {
            return Convert.toStr(body);
        }
        if (resolution.isObject() || resolution.isArray()) {
            return convertJsonBodyToString(body);
        }
        return JsonUtils.getJson().toJson(body);
    }

    /**
     * 将 RequestBodyData 解析为 Map
     * <p>
     * 如果 body 已经是 Map、JsonNode 或 JSON 对象字符串，直接解析为 Map；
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
        BodyResolution resolution = resolveBody(bodyData);

        if (!resolution.isObject() && !resolution.isArray()) {
            return Collections.emptyMap();
        }
        if (resolution.isObject()) {
            return convertToMap(body);
        }
        if (resolution.isArray()) {
            List<Map<String, Object>> mapList = convertToMapList(body);
            if (mapList != null && !mapList.isEmpty()) {
                return mapList.getFirst();
            }
        }
        return Collections.emptyMap();
    }

    /**
     * 将 RequestBodyData 解析为完整的 Map 列表。
     * <p>
     * JSON 数组返回完整列表；JSON 对象按单元素列表返回，兼容对象型数据按集合处理的旧逻辑。
     *
     * @param bodyData 请求Body数据
     * @return Map列表格式的body数据
     */
    public static List<Map<String, Object>> convertBodyToMapList(RequestBodyData bodyData) {
        if (bodyData == null || bodyData.getBody() == null) {
            return Collections.emptyList();
        }

        Object body = bodyData.getBody();
        BodyResolution resolution = resolveBody(bodyData);

        if (resolution.isArray()) {
            return convertToMapList(body);
        }
        if (resolution.isObject()) {
            return List.of(convertToMap(body));
        }
        return Collections.emptyList();
    }

    /**
     * 根据运行时对象类型推断Body的SchemaFieldTypeEnum类型
     * <p>
     * 支持Map、List、JsonNode、String、Boolean、Number等类型的自动推断。
     * String类型会尝试解析为JSON后递归推断。
     *
     * @param body         body对象
     * @param fallbackType 推断失败时的兜底类型
     * @return 推断出的SchemaFieldTypeEnum；body为null时返回fallbackType
     */
    public static SchemaFieldTypeEnum inferBodyType(Object body, SchemaFieldTypeEnum fallbackType) {
        switch (body) {
            case null -> {
                return fallbackType;
            }
            case Map<?, ?> ignored -> {
                return SchemaFieldTypeEnum.JSON;
            }
            case List<?> ignored -> {
                return SchemaFieldTypeEnum.JSON_ARRAY;
            }
            case JsonNode jsonNode -> {
                if (jsonNode.isObject()) {
                    return SchemaFieldTypeEnum.JSON;
                }
                if (jsonNode.isArray()) {
                    return SchemaFieldTypeEnum.JSON_ARRAY;
                }
                if (jsonNode.isBoolean()) {
                    return SchemaFieldTypeEnum.BOOLEAN;
                }
                if (jsonNode.isNumber()) {
                    return SchemaFieldTypeEnum.NUMBER;
                }
                return SchemaFieldTypeEnum.STRING;
            }
            case String str -> {
                try {
                    JsonNode jsonNode = OBJECT_MAPPER.readTree(str);
                    return inferBodyType(jsonNode, SchemaFieldTypeEnum.STRING);
                } catch (JsonProcessingException e) {
                    return SchemaFieldTypeEnum.STRING;
                }
            }
            case Boolean ignored -> {
                return SchemaFieldTypeEnum.BOOLEAN;
            }
            default -> {
            }
        }
        if (body instanceof Float || body instanceof Double) {
            return SchemaFieldTypeEnum.DECIMAL;
        }
        if (body instanceof Number) {
            return SchemaFieldTypeEnum.NUMBER;
        }
        return fallbackType != null ? fallbackType : SchemaFieldTypeEnum.JSON;
    }

    private static BodyTypeHandler selectEffectiveHandler(BodyTypeHandler declaredHandler, BodyTypeHandler inferredHandler) {
        if (declaredHandler == null) {
            return inferredHandler;
        }
        if (declaredHandler.supportsStructuredInference() && isStructured(inferredHandler)) {
            return inferredHandler;
        }
        return declaredHandler;
    }

    private static boolean isStructured(BodyTypeHandler handler) {
        return handler != null && (handler.shape() == BodyShape.OBJECT || handler.shape() == BodyShape.ARRAY);
    }

    private static Object normalizeBodyValue(Object body) {
        if (!(body instanceof String str)) {
            return body;
        }
        try {
            return OBJECT_MAPPER.readValue(str, Object.class);
        } catch (JsonProcessingException e) {
            return str;
        }
    }

    private static String convertJsonBodyToString(Object body) {
        if (!(body instanceof String str)) {
            return JsonUtils.getJson().toJson(body);
        }
        try {
            OBJECT_MAPPER.readTree(str);
            return str;
        } catch (JsonProcessingException e) {
            return JsonUtils.getJson().toJson(str);
        }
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

    /**
     * Body形态枚举，表示解析后的body结构类型
     */
    public enum BodyShape {
        SCALAR,
        OBJECT,
        ARRAY,
        UNKNOWN
    }

    /**
     * Body解析结果记录，包含声明类型、推断类型、有效类型和形态
     *
     * @param body          原始body对象
     * @param declaredType  声明的body类型
     * @param inferredType  运行时推断的body类型
     * @param effectiveType 最终生效的body类型
     * @param shape         body形态（SCALAR/OBJECT/ARRAY/UNKNOWN）
     */
    public record BodyResolution(Object body,
                                 SchemaFieldTypeEnum declaredType,
                                 SchemaFieldTypeEnum inferredType,
                                 SchemaFieldTypeEnum effectiveType,
                                 BodyShape shape) {

        static BodyResolution empty() {
            return new BodyResolution(null, null, null, null, BodyShape.UNKNOWN);
        }

        public boolean isScalar() {
            return shape == BodyShape.SCALAR;
        }

        public boolean isObject() {
            return shape == BodyShape.OBJECT;
        }

        public boolean isArray() {
            return shape == BodyShape.ARRAY;
        }
    }

    private record BodyTypeHandler(SchemaFieldTypeEnum type, BodyShape shape, boolean supportsStructuredInference) {

        static BodyTypeHandler scalar() {
            return new BodyTypeHandler(null, BodyShape.SCALAR, false);
        }

        static BodyTypeHandler object() {
            return new BodyTypeHandler(null, BodyShape.OBJECT, false);
        }

        static BodyTypeHandler array() {
            return new BodyTypeHandler(null, BodyShape.ARRAY, false);
        }

        BodyTypeHandler withType(SchemaFieldTypeEnum type) {
            return new BodyTypeHandler(type, shape, supportsStructuredInference);
        }

        BodyTypeHandler allowStructuredInference() {
            return new BodyTypeHandler(type, shape, true);
        }
    }
}
