package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.enums.FieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.utils.Sm4Util;
import org.phoenix.core.json.impl.jackson.JacksonImpl;
import org.phoenix.core.support.ArgumentException;

import java.io.IOException;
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
            String jsonStr = "{\"id\":\"1918130347095379969\",\"userCode\":\"c145c28bb21742d185af7d71ce3666f2\",\"username\":\"13958568288\",\"name\":\"李雪武\",\"gender\":\"男\",\"socialCreditCode\":null,\"phoneNumber\":\"15267018909\",\"status\":true,\"organizationList\":[{\"id\":\"91331102704750918G\",\"type\":\"enterprise\",\"typeName\":\"企业\",\"name\":\"浙江处州建设管理有限公司\"}]}";

            System.out.println(jsonStr);
            String base64String = Sm4Util.encryptToBase64String("SM4/CTR/PKCS5PADDING", "mbnfq0dwgzltcilw".getBytes(), "viti1sy1pza7zv2d".getBytes(), jsonStr.getBytes());
            System.out.println(base64String);
            // 创建RequestFieldMapping对象列表（使用新格式的param_code）
            List<RequestFieldMapping> requestFields = createExampleRequestFields();

            // 解析JSON并生成映射对象
            Map<String, Object> resultMap = parseJsonToMap(jsonStr, requestFields);

            // 打印结果
            System.out.println("解析结果:");
            ObjectMapper mapper = new ObjectMapper();
            System.out.println(mapper.writerWithDefaultPrettyPrinter().writeValueAsString(resultMap));

        } catch (IOException e) {
            e.printStackTrace();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 创建示例RequestFieldMapping对象列表（使用新格式的param_code）
     */
    private static List<RequestFieldMapping> createExampleRequestFields() {
        List<RequestFieldMapping> fields = new ArrayList<>();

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
        return fields;
    }

    /**
     * 创建并添加RequestFieldMapping到列表
     */
    private static void addField(List<RequestFieldMapping> fields,
                                 String paramCode,
                                 String paramPath,
                                 String paramType,
                                 String defaultValue) {
        RequestFieldMapping field = new RequestFieldMapping();
        field.setParamCode(paramCode);
        field.setParamPath(paramPath);
        field.setParamType(paramType);
        field.setDefaultValue(defaultValue);
        field.setRequired(false);
        fields.add(field);
    }

    /**
     * 将JSON数据解析为符合RequestFieldMapping定义的映射对象
     * 增加了必填字段校验和默认值填充功能
     *
     * @param jsonData      JSON数据字符串
     * @param requestFields API请求字段定义列表
     * @return 解析后的映射对象，键为paramCode，值为解析后的数据
     */
    public static Map<String, Object> parseJsonToMap(String jsonData, List<RequestFieldMapping> requestFields) {
        // 参数有效性验证
        if (jsonData == null || requestFields == null || requestFields.isEmpty()) {
            return Collections.emptyMap();
        }

        JsonNode rootNode;
        try {
            rootNode = OBJECT_MAPPER.readTree(jsonData);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        Map<String, Object> result = new HashMap<>();
        List<String> missingRequiredFields = new ArrayList<>();

        // 集合数据临时存储结构
        Map<String, List<Map<String, Object>>> collectionData = new HashMap<>();
        Map<String, Set<String>> collectionParamCodes = new HashMap<>();
        Map<String, String> paramCodeToShortName = new HashMap<>();

        // 预处理：收集所有集合相关的参数代码和短名称映射
        for (RequestFieldMapping field : requestFields) {
            if (field.getParamPath() != null && field.getParamType() != null && field.getParamType().contains("ARRAY")) {
                String[] pathParts = field.getParamPath().replaceFirst("^/", "").split("/");
                if (pathParts.length >= 2) {
                    String collectionName = pathParts[0];
                    // 初始化集合数据结构
                    collectionData.computeIfAbsent(collectionName, k -> new ArrayList<>());

                    // 收集参数代码
                    String paramCode = field.getParamCode();
                    if (paramCode.contains(".")) {
                        String collectionPrefix = paramCode.substring(0, paramCode.indexOf("."));
                        collectionParamCodes.computeIfAbsent(collectionPrefix, k -> new HashSet<>())
                                .add(paramCode);

                        // 保存短名称映射（移除前缀）
                        String shortName = paramCode.substring(paramCode.indexOf(".") + 1);
                        paramCodeToShortName.put(paramCode, shortName);
                    } else {
                        collectionParamCodes.computeIfAbsent(collectionName, k -> new HashSet<>())
                                .add(paramCode);
                        paramCodeToShortName.put(paramCode, paramCode);
                    }
                }
            }
        }

        // 解析所有字段
        for (RequestFieldMapping field : requestFields) {
            String paramPath = field.getParamPath();
            if (paramPath == null || paramPath.trim().isEmpty()) {
                // 检查必填字段
                if (Boolean.TRUE.equals(field.getRequired())) {
                    missingRequiredFields.add(field.getParamCode());
                }
                continue;
            }

            String[] pathParts = paramPath.replaceFirst("^/", "").split("/");

            // 处理集合类型字段
            if (pathParts.length > 1 && field.getParamType() != null && field.getParamType().contains("ARRAY")) {
                String collectionName = pathParts[0];
                String itemFieldName = pathParts[1];

                // 确保集合数据结构已初始化
                List<Map<String, Object>> collectionItems = collectionData.get(collectionName);
                if (collectionItems == null) {
                    // 检查必填字段
                    if (Boolean.TRUE.equals(field.getRequired())) {
                        missingRequiredFields.add(field.getParamCode());
                    }
                    continue;
                }

                // 处理集合数据
                if (rootNode.has(collectionName) && rootNode.get(collectionName).isArray()) {
                    ArrayNode arrayNode = (ArrayNode) rootNode.get(collectionName);

                    // 初始化集合项
                    ensureCollectionSize(collectionItems, arrayNode.size());

                    // 填充集合项数据，使用短名称作为键
                    String paramCode = field.getParamCode();
                    String shortName = paramCodeToShortName.getOrDefault(paramCode, paramCode);

                    for (int i = 0; i < arrayNode.size(); i++) {
                        JsonNode itemNode = arrayNode.get(i);
                        if (itemNode != null && itemNode.has(itemFieldName)) {
                            JsonNode valueNode = itemNode.get(itemFieldName);
                            // 处理空字符串情况
                            if (valueNode.isTextual() && valueNode.asText().isEmpty() &&
                                    field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                                Map<String, Object> itemMap = collectionItems.get(i);
                                itemMap.put(shortName, parseDefaultValue(field.getDefaultValue(), field.getParamType()));
                            } else {
                                Map<String, Object> itemMap = collectionItems.get(i);
                                // 使用短名称作为键（移除前缀）
                                itemMap.put(shortName, convertJsonNodeToValue(valueNode));
                                // 特殊处理：如果是id字段，清空其他字段
                                if ("id".equals(shortName)) {
                                    itemMap.clear();
                                    itemMap.put(shortName, convertJsonNodeToValue(valueNode));
                                }
                            }
                        } else if (Boolean.TRUE.equals(field.getRequired())) {
                            // 集合项中的必填字段缺失
                            missingRequiredFields.add(paramCode + " (item " + i + ")");
                        } else if (field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                            // 应用默认值
                            Map<String, Object> itemMap = collectionItems.get(i);
                            itemMap.put(shortName, parseDefaultValue(field.getDefaultValue(), field.getParamType()));
                        }
                    }
                } else if (Boolean.TRUE.equals(field.getRequired())) {
                    // 整个集合是必填的
                    missingRequiredFields.add(field.getParamCode());
                } else if (field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                    // 从paramCode中提取短名称
                    String paramCode = field.getParamCode();
                    String shortName = paramCode.contains(".")
                            ? paramCode.substring(paramCode.indexOf(".") + 1)
                            : paramCode;

                    // 为整个集合应用默认值
                    List<Map<String, Object>> defaultItems = parseDefaultArrayValue(field.getDefaultValue(), field.getParamType(), shortName);
                    collectionData.put(collectionName, defaultItems);
                }
            }
            // 处理普通字段
            else if (pathParts.length == 1) {
                if (rootNode.has(pathParts[0])) {
                    JsonNode valueNode = rootNode.get(pathParts[0]);
                    // 处理空字符串情况
                    if (valueNode.isTextual() && valueNode.asText().isEmpty() &&
                            field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                        result.put(field.getParamCode(), parseDefaultValue(field.getDefaultValue(), field.getParamType()));
                    } else if (!valueNode.isNull()) {
                        result.put(field.getParamCode(), convertJsonNodeToValue(valueNode));
                    } else if (Boolean.TRUE.equals(field.getRequired())) {
                        // 字段存在但值为null，且是必填字段
                        missingRequiredFields.add(field.getParamCode());
                    } else if (field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                        // 应用默认值
                        result.put(field.getParamCode(), parseDefaultValue(field.getDefaultValue(), field.getParamType()));
                    }
                } else if (Boolean.TRUE.equals(field.getRequired())) {
                    // 字段不存在且是必填字段
                    missingRequiredFields.add(field.getParamCode());
                } else if (field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                    // 应用默认值
                    result.put(field.getParamCode(), parseDefaultValue(field.getDefaultValue(), field.getParamType()));
                }
            }
        }

        // 处理必填字段缺失的情况
        if (!missingRequiredFields.isEmpty()) {
            throw new ArgumentException("Missing required fields: " + String.join(", ", missingRequiredFields));
        }

        // 将集合数据添加到结果中
        addCollectionsToResult(collectionData, collectionParamCodes, requestFields, result);
        return result;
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
        try {
            switch (fieldTypeEnum) {
                case BOOLEAN:
                case ARRAY_BOOLEAN:
                    // 处理布尔类型
                    // 无法识别的布尔值返回原值
                    return Boolean.parseBoolean(defaultValue);
                case NUMBER:
                case ARRAY_NUMBER:
                    // 处理数字类型 - 尝试整数解析
                    try {
                        return Integer.valueOf(defaultValue);
                    } catch (NumberFormatException e) {
                        // 尝试长整型解析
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
                    // 处理数组类型
                    try {
                        // 尝试解析JSON数组
                        return OBJECT_MAPPER.readValue(defaultValue, List.class);
                    } catch (Exception e) {
                        // 如果不是有效的JSON数组，将其作为单个元素的数组
                        return Collections.singletonList(defaultValue);
                    }
                case STRING:
                case ARRAY_STRING:
                default:
                    // 处理字符串类型或未知类型
                    return defaultValue;
            }
        } catch (Exception e) {
            // 解析过程中发生异常，返回原始字符串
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
     * 确保集合项数量与JSON数组长度一致
     *
     * @param collectionItems collectionItems
     * @param size            size
     */
    private static void ensureCollectionSize(List<Map<String, Object>> collectionItems, int size) {
        while (collectionItems.size() < size) {
            collectionItems.add(new HashMap<>());
        }
    }

    /**
     * 将集合数据添加到最终结果中
     *
     * @param collectionData       集合数据
     * @param collectionParamCodes 集合参数编码
     * @param requestFields        API字段映射
     * @param result               最终结果
     */
    private static void addCollectionsToResult(
            Map<String, List<Map<String, Object>>> collectionData,
            Map<String, Set<String>> collectionParamCodes,
            List<RequestFieldMapping> requestFields,
            Map<String, Object> result) {

        for (Map.Entry<String, List<Map<String, Object>>> entry : collectionData.entrySet()) {
            String collectionName = entry.getKey();
            List<Map<String, Object>> collectionItems = entry.getValue();

            // 找到对应的集合参数代码集合
            Set<String> paramCodes = null;
            for (String prefix : collectionParamCodes.keySet()) {
                if (prefix.equals(collectionName) || collectionName.startsWith(prefix)) {
                    paramCodes = collectionParamCodes.get(prefix);
                    break;
                }
            }

            if (paramCodes == null || paramCodes.isEmpty()) {
                continue;
            }

            // 找到所有映射到该集合的字段
            for (RequestFieldMapping field : requestFields) {
                if (field.getParamPath() != null && field.getParamPath().equals("/" + collectionName)) {
                    // 复制集合项，保持原有结构
                    result.put(field.getParamCode(), new ArrayList<>(collectionItems));
                }
            }
        }
    }

    /**
     * 将JsonNode转换为Java对象
     *
     * @param node JsonNode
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
}
