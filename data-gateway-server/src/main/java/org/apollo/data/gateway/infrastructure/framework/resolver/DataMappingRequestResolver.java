package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.utils.Sm4Util;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.ArgumentException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * JSON数据解析工具类，用于根据RequestFieldMapping定义解析JSON数据
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
public class DataMappingRequestResolver {

    public final static ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;

    public static void main(String[] args) {
        try {
            // 示例JSON数据
            String jsonStr = "[{\"id\":\"1918130347095379969\",\"userCode\":\"c145c28bb21742d185af7d71ce3666f2\",\"username\":\"13958568288\",\"name\":\"李雪武\",\"gender\":\"男\",\"socialCreditCode\":null,\"phoneNumber\":\"15267018909\",\"status\":true,\"organizationList\":[{\"id\":\"91331102704750918G\",\"type\":\"enterprise\",\"typeName\":\"企业\",\"name\":\"浙江处州建设管理有限公司\"}]}]";

            System.out.println(jsonStr);
            String base64String = Sm4Util.encryptToBase64String("SM4/CTR/PKCS5PADDING", "mbnfq0dwgzltcilw".getBytes(), "viti1sy1pza7zv2d".getBytes(), jsonStr.getBytes());
            System.out.println(base64String);

            // 创建RequestFieldMapping对象列表（使用新格式的param_code）
            List<DataFieldMapping> requestFields = createExampleRequestFields();

            // 解析JSON并生成映射对象
            List<Map<String, Object>> resultMap = parseJsonToList(jsonStr, requestFields);

            // 打印结果
            System.out.println("解析结果:");
            ObjectMapper mapper = new ObjectMapper();
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(resultMap));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 创建示例RequestFieldMapping对象列表（使用新格式的param_code）
     *
     * @return List<RequestFieldMapping>
     */
    private static List<DataFieldMapping> createExampleRequestFields() {
        List<DataFieldMapping> fields = new ArrayList<>();

        // 创建基本字段
        addField(fields, "user_id", "/id", "STRING", null);
        addField(fields, "user_code", "/userCode", "STRING", null);
        addField(fields, "user_name", "/username", "STRING", null);
        addField(fields, "real_name", "/name", "STRING", null);
        addField(fields, "gender", "/gender", "STRING", null);
        addField(fields, "phone_number", "/phoneNumber", "STRING", "15267012790");
        addField(fields, "account_status", "/status", "BOOLEAN", null);

        // 创建组织列表字段（新格式）
        addField(fields, "organizationList", "/organizationList", "ARRAY", null);
        addField(fields, "organizationList.id", "/organizationList/id", "ARRAY_STRING", null);
        addField(fields, "organizationList.type", "/organizationList/type", "ARRAY_STRING", null);
        addField(fields, "organizationList.typeName", "/organizationList/typeName", "ARRAY_STRING", null);
        addField(fields, "organizationList.name", "/organizationList/name", "ARRAY_STRING", null);

        // 创建组织列表字段（新格式）
        addField(fields, "organizations", "/organizationList", "ARRAY", null);
        addField(fields, "organizations.id", "/organizationList/id", "ARRAY_STRING", null);
        addField(fields, "organizations.type", "/organizationList/type", "ARRAY_STRING", null);
        addField(fields, "organizations.typeName", "/organizationList/typeName", "ARRAY_STRING", null);
        addField(fields, "organizations.name", "/organizationList/name", "ARRAY_STRING", null);
        return fields;
    }

    /**
     * 创建并添加RequestFieldMapping到列表
     */
    private static void addField(List<DataFieldMapping> fields,
                                 String paramCode,
                                 String paramPath,
                                 String paramType,
                                 String defaultValue) {
        DataFieldMapping field = new DataFieldMapping();
        field.setParamCode(paramCode);
        field.setParamPath(paramPath);
        field.setParamType(paramType);
        field.setDefaultValue(defaultValue);
        field.setRequired(false);
        fields.add(field);
    }


    public static List<Map<String, Object>> parseJsonToList(String jsonData, List<DataFieldMapping> requestFields) {
        // 参数有效性验证
        if (jsonData == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyList();
        }

        JsonNode rootNode = parseJson(jsonData);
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
            Map<String, Object> result = parseJsonToMap(jsonData, requestFields);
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

        JsonNode rootNode = parseJson(jsonData);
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
            if (isCollectionField(field)) {
                String[] pathParts = field.getParamPath().replaceFirst("^/", "").split("/");
                if (pathParts.length >= 2) {
                    String collectionName = pathParts[0];

                    // 初始化集合数据结构
                    data.collectionItems.computeIfAbsent(collectionName, k -> new ArrayList<>());

                    // 收集参数代码
                    String paramCode = field.getParamCode();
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
        return fieldMapping.getParamPath() != null && fieldMapping.getParamType() != null && fieldMapping.getParamType().contains("ARRAY");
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
        if (pathParts.length > 1 && isCollectionField(fieldMapping)) {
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
            itemMap.put(shortName, parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()));
        } else {
            Map<String, Object> itemMap = collectionItems.get(index);
            // 使用短名称作为键（移除前缀）
            itemMap.put(shortName, convertJsonNodeToValue(valueNode));
            // 特殊处理：如果是id字段，清空其他字段
            if ("id".equals(shortName)) {
                itemMap.clear();
                itemMap.put(shortName, convertJsonNodeToValue(valueNode));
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
                result.put(fieldMapping.getParamCode(), parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()));
            } else if (!valueNode.isNull()) {
                result.put(fieldMapping.getParamCode(), convertJsonNodeToValue(valueNode));
            } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
                // 字段存在但值为null，且是必填字段
                missingRequiredFields.add(fieldMapping.getParamCode());
            } else if (hasDefaultValue(fieldMapping)) {
                // 应用默认值
                result.put(fieldMapping.getParamCode(), parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()));
            }
        } else if (Boolean.TRUE.equals(fieldMapping.getRequired())) {
            // 字段不存在且是必填字段
            missingRequiredFields.add(fieldMapping.getParamCode());
        } else if (hasDefaultValue(fieldMapping)) {
            // 应用默认值
            result.put(fieldMapping.getParamCode(), parseDefaultValue(fieldMapping.getDefaultValue(), fieldMapping.getParamType()));
        }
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
    private static Object parseDefaultValue(String defaultValue, String paramType) {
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
                case ARRAY_BOOLEAN:
                    return Boolean.parseBoolean(defaultValue);
                case NUMBER:
                case ARRAY_NUMBER:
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
                case ARRAY_BIG_DECIMAL:
                    try {
                        return new BigDecimal(defaultValue);
                    } catch (Exception ex) {
                        throw new ArgumentException("浮点数默认值[" + defaultValue + "]无法解析");
                    }
                case LOCAL_DATE:
                case ARRAY_LOCAL_DATE:
                    try {
                        return LocalDate.parse(defaultValue, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (Exception ex) {
                        throw new ArgumentException("日期默认值[" + defaultValue + "]无法解析");
                    }
                case LOCAL_DATE_TIME:
                case ARRAY_LOCAL_DATE_TIME:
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
                case STRING:
                case ARRAY_STRING:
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

        if (parsedValue instanceof List) {
            List<?> listValue = (List<?>) parsedValue;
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
        // 集合数据
        Map<String, List<Map<String, Object>>> collectionItems = new HashMap<>();
        // 集合参数代码
        Map<String, Set<String>> collectionParamCodes = new HashMap<>();
        // 参数代码到短名称的映射
        Map<String, String> paramCodeToShortName = new HashMap<>();
    }
}
