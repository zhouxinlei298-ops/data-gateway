package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import com.github.sparkzxl.core.support.ArgumentException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * JSON数据映射解析工具类。
 * <p>
 * 根据DataFieldMapping字段映射定义，将JSON原始数据解析并映射为符合目标API要求的数据结构。
 * 支持普通字段提取、嵌套对象处理、集合（数组）类型字段的批量映射，以及必填字段校验、
 * 默认值填充和值映射转换等功能。
 * <p>
 * 核心能力：
 * <ul>
 *   <li>JSON字符串/JsonNode/Map列表到目标Map结构的解析</li>
 *   <li>基于paramPath的路径导航提取字段值</li>
 *   <li>ARRAY类型集合字段的自动拆分与重组</li>
 *   <li>必填字段缺失时抛出ArgumentException</li>
 *   <li>默认值按字段类型（BOOLEAN/NUMBER/BIG_DECIMAL/LOCAL_DATE等）自动类型推断</li>
 *   <li>值映射（valueMapping）将源值转换为目标值</li>
 * </ul>
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
@Slf4j
public class DataMappingRequestResolver {

    /**
     * 全局共享的Jackson ObjectMapper实例
     */
    public final static ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;


    /**
     * 将JSON字符串解析为符合字段映射定义的Map列表
     *
     * @param jsonData      JSON数据字符串
     * @param requestFields API请求字段映射定义列表
     * @return 解析后的Map列表，每个Map对应一条数据记录；参数无效时返回空列表
     */
    public static List<Map<String, Object>> parseJsonToList(String jsonData, List<DataFieldMapping> requestFields) {
        // 参数有效性验证
        if (jsonData == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyList();
        }

        return parseJsonToList(parseJson(jsonData), requestFields);
    }

    /**
     * 将Map列表解析为符合字段映射定义的Map列表
     *
     * @param dataList      原始数据Map列表
     * @param requestFields API请求字段映射定义列表
     * @return 解析后的Map列表；参数无效时返回空列表
     */
    public static List<Map<String, Object>> parseJsonToList(List<Map<String, Object>> dataList,
                                                            List<DataFieldMapping> requestFields) {
        if (dataList == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyList();
        }
        JsonNode rootNode = OBJECT_MAPPER.valueToTree(dataList);
        return parseJsonToList(rootNode, requestFields);
    }

    /**
     * 将JsonNode解析为符合字段映射定义的Map列表
     * <p>
     * 支持数组类型和对象类型的JsonNode：数组类型逐条解析，对象类型包装为单元素列表。
     *
     * @param rootNode      JsonNode根节点
     * @param requestFields API请求字段映射定义列表
     * @return 解析后的Map列表；参数无效时返回空列表
     */
    public static List<Map<String, Object>> parseJsonToList(JsonNode rootNode, List<DataFieldMapping> requestFields) {
        if (rootNode == null || rootNode.isNull() || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> results = new ArrayList<>();

        // 预处理集合数据结构
        CollectionData collectionData = preprocessCollectionData(requestFields);

        if (rootNode.isArray()) {
            ArrayNode arrayNode = (ArrayNode) rootNode;
            for (int i = 0; i < arrayNode.size(); i++) {
                JsonNode itemNode = arrayNode.get(i);
                Map<String, Object> result = new HashMap<>();
                List<String> missingRequiredFields = new ArrayList<>();

                // 解析所有字段
                for (DataFieldMapping field : requestFields) {
                    processField(itemNode, field, result, collectionData, missingRequiredFields);
                }

                // 处理必填字段缺失的情况
                validateRequiredFields(missingRequiredFields);

                // 将集合数据添加到结果中
                addCollectionsToResult(collectionData, requestFields, result);

                results.add(result);
            }
        } else {
            // 兼容原有的对象处理方式
            Map<String, Object> result = parseJsonToMap(rootNode, requestFields);
            results.add(result);
        }
        return results;
    }

    /**
     * 将JSON数据解析为符合RequestFieldMapping定义的映射对象
     * 增加了必填字段校验和默认值填充功能
     *
     * @param jsonData      JSON数据字符串
     * @param requestFields API请求字段定义列表
     * @return 解析后的映射对象，键为paramCode，值为解析后的数据
     */
    public static Map<String, Object> parseJsonToMap(String jsonData, List<DataFieldMapping> requestFields) {
        // 参数有效性验证
        if (jsonData == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyMap();
        }

        return parseJsonToMap(parseJson(jsonData), requestFields);
    }

    /**
     * 将Map数据解析为符合字段映射定义的Map对象
     *
     * @param data          原始数据Map
     * @param requestFields API请求字段映射定义列表
     * @return 解析后的映射对象；参数无效时返回空Map
     */
    public static Map<String, Object> parseJsonToMap(Map<String, Object> data, List<DataFieldMapping> requestFields) {
        if (data == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyMap();
        }
        JsonNode rootNode = OBJECT_MAPPER.valueToTree(data);
        return parseJsonToMap(rootNode, requestFields);
    }

    /**
     * 将JsonNode解析为符合字段映射定义的Map对象
     * <p>
     * 遍历字段映射定义，按paramPath路径从JsonNode中提取值，支持普通字段和集合字段，
     * 并执行必填校验和默认值填充。
     *
     * @param rootNode      JsonNode根节点
     * @param requestFields API请求字段映射定义列表
     * @return 解析后的映射对象；参数无效时返回空Map
     */
    public static Map<String, Object> parseJsonToMap(JsonNode rootNode, List<DataFieldMapping> requestFields) {
        log.debug("requestFields:{}", JsonUtils.getJson().toJsonPretty(requestFields));
        if (rootNode == null || rootNode.isNull() || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, Object> result = new HashMap<>();
        List<String> missingRequiredFields = new ArrayList<>();

        // 预处理集合数据结构
        CollectionData collectionData = preprocessCollectionData(requestFields);

        // 解析所有字段
        for (DataFieldMapping field : requestFields) {
            processField(rootNode, field, result, collectionData, missingRequiredFields);
        }

        // 处理必填字段缺失的情况
        validateRequiredFields(missingRequiredFields);

        // 将集合数据添加到结果中
        addCollectionsToResult(collectionData, requestFields, result);

        return result;
    }

    /**
     * 解析JSON字符串为JsonNode
     */
    private static JsonNode parseJson(String jsonData) {
        try {
            return OBJECT_MAPPER.readTree(jsonData);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("解析JSON数据失败: " + e.getMessage(), e);
        }
    }

    /**
     * 预处理集合数据结构
     */
    private static CollectionData preprocessCollectionData(List<DataFieldMapping> requestFields) {
        CollectionData data = new CollectionData();

        for (DataFieldMapping field : requestFields) {
            if (isArrayContainerField(field)) {
                String collectionName = pathFirstPart(field.getParamPath());
                if (collectionName != null) {
                    data.collectionItems.computeIfAbsent(collectionName, key -> new ArrayList<>());
                    data.collectionNames.add(collectionName);
                }
            }
        }

        for (DataFieldMapping field : requestFields) {
            String[] pathParts = normalizePathParts(field.getParamPath());
            if (pathParts.length >= 2 && data.collectionNames.contains(pathParts[0])) {
                String collectionName = pathParts[0];
                data.collectionItems.computeIfAbsent(collectionName, key -> new ArrayList<>());

                // 收集参数代码
                String paramCode = field.getParamCode();
                if (paramCode != null && !paramCode.isBlank()) {
                    if (paramCode.contains(".")) {
                        String collectionPrefix = paramCode.substring(0, paramCode.indexOf("."));
                        data.collectionParamCodes.computeIfAbsent(collectionPrefix, k -> new HashSet<>())
                                .add(paramCode);

                        // 保存短名称映射（移除前缀）
                        String shortName = paramCode.substring(paramCode.indexOf(".") + 1);
                        data.paramCodeToShortName.put(paramCode, shortName);
                    } else {
                        data.collectionParamCodes.computeIfAbsent(collectionName, k -> new HashSet<>())
                                .add(paramCode);
                        data.paramCodeToShortName.put(paramCode, paramCode);
                    }
                }
            }
        }

        return data;
    }

    /**
     * 检查是否为集合字段
     *
     * @param fieldMapping API字段映射
     * @return boolean
     */
    private static boolean isCollectionField(DataFieldMapping fieldMapping) {
        return isArrayContainerField(fieldMapping);
    }

    private static boolean isArrayContainerField(DataFieldMapping fieldMapping) {
        return fieldMapping.getParamPath() != null
                && FieldTypeEnum.ARRAY.getCode().equals(fieldMapping.getParamType());
    }

    private static String pathFirstPart(String path) {
        String[] pathParts = normalizePathParts(path);
        return pathParts.length > 0 ? pathParts[0] : null;
    }

    private static String[] normalizePathParts(String path) {
        if (path == null || path.isBlank()) {
            return new String[0];
        }
        return path.replaceFirst("^/", "").split("/");
    }

    /**
     * 处理单个字段
     *
     * @param rootNode              json节点
     * @param fieldMapping          API字段映射
     * @param result                最终结果
     * @param collectionData        集合数据结构
     * @param missingRequiredFields 必填字段缺失集合
     */
    private static void processField(JsonNode rootNode,
                                     DataFieldMapping fieldMapping,
                                     Map<String, Object> result,
                                     CollectionData collectionData,
                                     List<String> missingRequiredFields) {
        String paramPath = fieldMapping.getParamPath();
        if (paramPath == null || paramPath.trim().isEmpty()) {
            checkRequiredField(fieldMapping, missingRequiredFields);
            return;
        }

        String[] pathParts = paramPath.replaceFirst("^/", "").split("/");

        // 处理集合类型字段
        if (pathParts.length > 1 && collectionData.collectionNames.contains(pathParts[0])) {
            processCollectionField(rootNode, fieldMapping, pathParts, collectionData, missingRequiredFields);
        }
        // 处理普通字段
        else if (pathParts.length == 1) {
            processNormalField(rootNode, fieldMapping, pathParts[0], result, missingRequiredFields);
        }
    }

    /**
     * 处理集合字段
     *
     * @param rootNode              json节点
     * @param fieldMapping          API字段映射
     * @param pathParts             集合切片字段集合
     * @param collectionData        集合数据结构
     * @param missingRequiredFields 必填字段缺失集合
     */
    private static void processCollectionField(JsonNode rootNode,
                                               DataFieldMapping fieldMapping,
                                               String[] pathParts,
                                               CollectionData collectionData,
                                               List<String> missingRequiredFields) {
        String collectionName = pathParts[0];
        String itemFieldName = pathParts[1];

        // 确保集合数据结构已初始化
        List<Map<String, Object>> collectionItems = collectionData.collectionItems.get(collectionName);
        if (collectionItems == null) {
            checkRequiredField(fieldMapping, missingRequiredFields);
            return;
        }

        // 处理集合数据
        if (rootNode.has(collectionName) && rootNode.get(collectionName).isArray()) {
            ArrayNode arrayNode = (ArrayNode) rootNode.get(collectionName);

            // 初始化集合项
            ensureCollectionSize(collectionItems, arrayNode.size());

            // 填充集合项数据
            String paramCode = fieldMapping.getParamCode();
            String shortName = collectionData.paramCodeToShortName.getOrDefault(paramCode, paramCode);

            for (int i = 0; i < arrayNode.size(); i++) {
                JsonNode itemNode = arrayNode.get(i);
                if (itemNode != null && itemNode.has(itemFieldName)) {
                    JsonNode valueNode = itemNode.get(itemFieldName);
                    processCollectionItem(valueNode, fieldMapping, collectionItems, i, shortName);
                } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
                    // 集合项中的必填字段缺失
                    missingRequiredFields.add(paramCode + " (item " + i + ")");
                } else if (hasDefaultValue(fieldMapping)) {
                    // 应用默认值
                    setDefaultValue(collectionItems.get(i), shortName, fieldMapping);
                }
            }
        } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
            // 整个集合是必填的
            missingRequiredFields.add(fieldMapping.getParamCode());
        } else if (hasDefaultValue(fieldMapping)) {
            // 为整个集合应用默认值
            String paramCode = fieldMapping.getParamCode();
            String shortName = paramCode.contains(".")
                    ? paramCode.substring(paramCode.indexOf(".") + 1)
                    : paramCode;

            List<Map<String, Object>> defaultItems = parseDefaultArrayValue(fieldMapping.getDefaultValue(),
                    fieldMapping.getParamType(), shortName);
            collectionData.collectionItems.put(collectionName, defaultItems);
        }
    }

    /**
     * 处理集合项
     *
     * @param valueNode       json节点
     * @param fieldMapping    API字段映射
     * @param collectionItems 集合数据
     * @param index           下标
     * @param shortName       短名称
     */
    private static void processCollectionItem(JsonNode valueNode, DataFieldMapping fieldMapping,
                                              List<Map<String, Object>> collectionItems, int index, String shortName) {
        // 处理空字符串情况
        if (valueNode.isTextual() && valueNode.asText().isEmpty() && hasDefaultValue(fieldMapping)) {
            Map<String, Object> itemMap = collectionItems.get(index);
            itemMap.put(shortName, applyValueMapping(parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()), fieldMapping));
        } else {
            Map<String, Object> itemMap = collectionItems.get(index);
            // 使用短名称作为键（移除前缀），并应用值映射
            itemMap.put(shortName, applyValueMapping(convertJsonNodeToValue(valueNode), fieldMapping));
            // 特殊处理：如果是id字段，清空其他字段
            if ("id".equals(shortName)) {
                itemMap.clear();
                itemMap.put(shortName, applyValueMapping(convertJsonNodeToValue(valueNode), fieldMapping));
            }
        }
    }

    /**
     * 处理普通字段
     *
     * @param rootNode              json节点
     * @param fieldMapping          API字段映射
     * @param fieldName             字段名称
     * @param result                最终结果
     * @param missingRequiredFields 必填字段缺失集合
     */
    private static void processNormalField(JsonNode rootNode, DataFieldMapping fieldMapping, String fieldName,
                                           Map<String, Object> result, List<String> missingRequiredFields) {
        if (rootNode.has(fieldName)) {
            JsonNode valueNode = rootNode.get(fieldName);
            // 处理空字符串情况
            if (valueNode.isTextual() && valueNode.asText().isEmpty() && hasDefaultValue(fieldMapping)) {
                result.put(fieldMapping.getParamCode(), applyValueMapping(parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()), fieldMapping));
            } else if (!valueNode.isNull()) {
                result.put(fieldMapping.getParamCode(), applyValueMapping(convertJsonNodeToValue(valueNode), fieldMapping));
            } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
                // 字段存在但值为null，且是必填字段
                missingRequiredFields.add(fieldMapping.getParamCode());
            } else if (hasDefaultValue(fieldMapping)) {
                // 应用默认值
                result.put(fieldMapping.getParamCode(), applyValueMapping(parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()), fieldMapping));
            }
        } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
            // 字段不存在且是必填字段
            missingRequiredFields.add(fieldMapping.getParamCode());
        } else if (hasDefaultValue(fieldMapping)) {
            // 应用默认值
            result.put(fieldMapping.getParamCode(), applyValueMapping(parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()), fieldMapping));
        }
    }

    /**
     * 应用值映射规则，将源值转换为目标值
     * 如果值不在映射规则中，保留原值
     *
     * @param value        原始值
     * @param fieldMapping 字段映射配置
     * @return 映射后的值或原值
     */
    private static Object applyValueMapping(Object value, DataFieldMapping fieldMapping) {
        if (value == null || fieldMapping.getValueMapping() == null || fieldMapping.getValueMapping().isEmpty()) {
            return value;
        }
        String key = String.valueOf(value);
        String mappedValue = fieldMapping.getValueMapping().get(key);
        return mappedValue != null ? mappedValue : value;
    }

    /**
     * 检查字段是否有默认值
     *
     * @param fieldMapping API字段映射
     * @return boolean
     */
    private static boolean hasDefaultValue(DataFieldMapping fieldMapping) {
        return fieldMapping.getDefaultValue() != null && !fieldMapping.getDefaultValue().isEmpty();
    }

    /**
     * 检查必填字段
     *
     * @param fieldMapping          API字段映射
     * @param missingRequiredFields 必填字段缺失集合
     */
    private static void checkRequiredField(DataFieldMapping fieldMapping, List<String> missingRequiredFields) {
        if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
            missingRequiredFields.add(fieldMapping.getParamCode());
        }
    }

    /**
     * 设置默认值
     *
     * @param map          map
     * @param key          字段名
     * @param fieldMapping API字段映射
     */
    private static void setDefaultValue(Map<String, Object> map, String key, DataFieldMapping fieldMapping) {
        map.put(key, parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()));
    }

    /**
     * 确保集合项数量与JSON数组长度一致
     *
     * @param collectionItems 集合数据
     * @param size            大小
     */
    private static void ensureCollectionSize(List<Map<String, Object>> collectionItems, int size) {
        while (collectionItems.size() < size) {
            collectionItems.add(new HashMap<>());
        }
    }

    /**
     * 将集合数据添加到最终结果中
     *
     * @param collectionData   集合数据结构
     * @param fieldMappingList API字段映射集合
     * @param result           最终结果
     */
    private static void addCollectionsToResult(
            CollectionData collectionData,
            List<DataFieldMapping> fieldMappingList,
            Map<String, Object> result) {

        for (Map.Entry<String, List<Map<String, Object>>> entry : collectionData.collectionItems.entrySet()) {
            String collectionName = entry.getKey();
            List<Map<String, Object>> collectionItems = entry.getValue();

            // 找到对应的集合参数代码集合
            Set<String> paramCodes = null;
            for (String prefix : collectionData.collectionParamCodes.keySet()) {
                if (prefix.equals(collectionName) || collectionName.startsWith(prefix)) {
                    paramCodes = collectionData.collectionParamCodes.get(prefix);
                    break;
                }
            }

            if (paramCodes == null || paramCodes.isEmpty()) {
                continue;
            }

            // 找到所有映射到该集合的字段
            for (DataFieldMapping fieldMapping : fieldMappingList) {
                if (fieldMapping.getParamPath() != null && fieldMapping.getParamPath().equals("/" + collectionName)) {
                    // 复制集合项，保持原有结构
                    result.put(fieldMapping.getParamCode(), new ArrayList<>(collectionItems));
                }
            }
        }
    }

    /**
     * 验证必填字段
     *
     * @param missingRequiredFields 必填字段缺失集合
     */
    private static void validateRequiredFields(List<String> missingRequiredFields) {
        if (!missingRequiredFields.isEmpty()) {
            throw new ArgumentException("缺少必填字段: " + String.join(", ", missingRequiredFields));
        }
    }

    /**
     * 解析默认值字符串为适当的Java对象
     *
     * @param defaultValue 默认值
     * @param paramType    参数类型
     * @return Object
     */
    public static Object parseDefaultValue(String defaultValue, String paramType) {
        if (defaultValue == null || defaultValue.isEmpty()) {
            return null;
        }

        if (paramType == null) {
            return defaultValue;
        }

        FieldTypeEnum fieldTypeEnum = FieldTypeEnum.get(paramType);
        ArgumentAssert.notNull(fieldTypeEnum, "字段类型【{}】无法解析", paramType);
        try {
            switch (fieldTypeEnum) {
                case BOOLEAN:
                    return Boolean.parseBoolean(defaultValue);
                case NUMBER:
                    try {
                        return Integer.valueOf(defaultValue);
                    } catch (NumberFormatException e) {
                        try {
                            return Long.valueOf(defaultValue);
                        } catch (NumberFormatException ex) {
                            throw new ArgumentException("Number默认值[" + defaultValue + "]无法解析");
                        }
                    }
                case BIG_DECIMAL:
                    try {
                        return new BigDecimal(defaultValue);
                    } catch (Exception ex) {
                        throw new ArgumentException("浮点数默认值[" + defaultValue + "]无法解析");
                    }
                case LOCAL_DATE:
                    try {
                        return LocalDate.parse(defaultValue, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (Exception ex) {
                        throw new ArgumentException("日期默认值[" + defaultValue + "]无法解析");
                    }
                case LOCAL_DATE_TIME:
                    try {
                        return LocalDateTime.parse(defaultValue, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    } catch (Exception ex) {
                        throw new ArgumentException("时间默认值[" + defaultValue + "]无法解析");
                    }
                case ARRAY:
                    try {
                        return OBJECT_MAPPER.readValue(defaultValue, List.class);
                    } catch (Exception e) {
                        return Collections.singletonList(defaultValue);
                    }
                case OBJECT:
                    try {
                        return OBJECT_MAPPER.readValue(defaultValue, Map.class);
                    } catch (Exception e) {
                        return defaultValue;
                    }
                case STRING:
                default:
                    return defaultValue;
            }
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * 解析默认数组值
     *
     * @param defaultValue 默认值
     * @param paramType    参数类型
     * @param shortName    短名称
     * @return List<Map < String, Object>>
     */
    private static List<Map<String, Object>> parseDefaultArrayValue(String defaultValue, String paramType, String shortName) {
        List<Map<String, Object>> result = new ArrayList<>();

        // 简化处理，实际可能需要更复杂的JSON解析
        Object parsedValue = parseDefaultValue(defaultValue, paramType);

        if (parsedValue instanceof List<?> listValue) {
            for (Object item : listValue) {
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put(shortName, item);
                result.add(itemMap);
            }
        } else {
            // 单个值作为数组的唯一元素
            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put(shortName, parsedValue);
            result.add(itemMap);
        }

        return result;
    }

    /**
     * 将JsonNode转换为Java对象
     *
     * @param node json节点
     * @return Object
     */
    private static Object convertJsonNodeToValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        } else if (node.isBoolean()) {
            return node.asBoolean();
        } else if (node.isNumber()) {
            if (node.isInt()) {
                return node.asInt();
            } else if (node.isLong()) {
                return node.asLong();
            } else if (node.isDouble()) {
                return node.asDouble();
            } else {
                return new BigDecimal(node.asText());
            }
        } else if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            for (JsonNode element : node) {
                list.add(convertJsonNodeToValue(element));
            }
            return list;
        } else if (node.isObject()) {
            Map<String, Object> map = new HashMap<>();
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                map.put(field.getKey(), convertJsonNodeToValue(field.getValue()));
            }
            return map;
        } else {
            return node.asText();
        }
    }

    /**
     * description: 集合数据结构
     *
     * @author zhouxinlei
     * @since 2025-06-22 14:28:41
     */
    private static class CollectionData {
        /**
         * 集合名称到集合数据项列表的映射
         */
        Map<String, List<Map<String, Object>>> collectionItems = new HashMap<>();
        /**
         * 集合字段路径名称集合。
         */
        Set<String> collectionNames = new HashSet<>();
        /**
         * 集合前缀到该集合下所有参数代码集合的映射
         */
        Map<String, Set<String>> collectionParamCodes = new HashMap<>();
        /**
         * 参数代码（含前缀）到短名称（去除前缀）的映射
         */
        Map<String, String> paramCodeToShortName = new HashMap<>();
    }
}
