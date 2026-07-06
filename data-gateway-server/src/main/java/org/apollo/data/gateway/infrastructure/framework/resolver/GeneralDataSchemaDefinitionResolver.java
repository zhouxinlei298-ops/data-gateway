package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.fasterxml.jackson.core.type.TypeReference;
import com.github.sparkzxl.core.base.result.R;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.*;
import org.apollo.data.gateway.infrastructure.framework.resolver.processor.FieldGetValueProcessor;
import org.apollo.data.gateway.infrastructure.framework.resolver.processor.FieldProcessor;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 标准数据Schema定义解析处理器
 * <p>
 * 将API请求和响应数据根据Schema定义映射到标准数据结构中，支持嵌套对象递归处理。
 * <p>
 * 核心能力：
 * <ul>
 *   <li>请求解析：根据Schema定义解析请求数据，提取REQUEST_DATA角色字段</li>
 *   <li>请求结构构建：根据Schema定义构建目标API请求结构，支持多数据源字段填充</li>
 *   <li>JSON数据处理：将数据映射到指定的Schema结构</li>
 *   <li>响应解析：将响应数据按角色（状态码/消息/错误码/结果数据）转换为统一的R对象</li>
 * </ul>
 * <p>
 * 请求结构构建支持的数据源：
 * <ul>
 *   <li>ENVIRONMENT_VARIABLE - 从目标应用环境变量获取</li>
 *   <li>TRANSFORM_TASK - 从转换任务上下文获取</li>
 *   <li>REQUEST_PARAM - 从请求参数获取</li>
 * </ul>
 * <p>
 * 响应字段角色：
 * <ul>
 *   <li>STATUS_CODE - 状态码</li>
 *   <li>STATUS_MESSAGE - 状态消息</li>
 *   <li>ERROR_CODE - 错误码</li>
 *   <li>ERROR_MESSAGE - 错误信息</li>
 *   <li>RESULT_DATA - 结果数据</li>
 * </ul>
 * <p>
 * 缓存策略：使用ConcurrentHashMap本地缓存，以Schema定义SHA-256摘要为key避免重复反序列化。
 *
 * @author zhouxinlei
 * @since 2025-06-22 14:56:59
 */
@Slf4j
@Component
public class GeneralDataSchemaDefinitionResolver implements DataSchemaDefinitionResolver {

    /**
     * Map类型的JSON反序列化TypeReference常量
     */
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE = new TypeReference<>() {
    };

    /**
     * 字段角色到处理器的映射
     */
    private final Map<String, FieldProcessor> responseProcessorMap = new LinkedHashMap<>();

    /**
     * 字段值获取到处理器的映射
     */
    private final Map<String, FieldGetValueProcessor> fieldGetValueProcessorMap = new LinkedHashMap<>();

    /**
     * 请求Schema定义本地缓存（key为schema字符串SHA-256摘要）
     */
    private final Map<String, RequestSchemaDefinition> requestSchemaCache = new ConcurrentHashMap<>();

    /**
     * 响应Schema定义本地缓存（key为schema字符串SHA-256摘要）
     */
    private final Map<String, ResponseSchemaDefinition> responseSchemaCache = new ConcurrentHashMap<>();

    /**
     * 环境变量仓储，用于根据目标应用appId获取环境变量配置
     */
    @Autowired
    private EnvironmentVariableRepository environmentVariableRepository;


    /**
     * 初始化处理器映射
     * <p>
     * 注册响应字段处理器和字段值获取处理器
     */
    @PostConstruct
    public void init() {
        // 注册响应字段处理器（按角色 -> 处理器映射）
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_CODE.getCode(), FieldProcessor.STATUS_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode(), FieldProcessor.STATUS_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_CODE.getCode(), FieldProcessor.ERROR_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode(), FieldProcessor.ERROR_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.RESULT_DATA.getCode(), FieldProcessor.RESULT_DATA_PROCESSOR);

        // 注册字段值获取处理器（按数据源 -> 处理器映射）
        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.ENVIRONMENT_VARIABLE.getCode(), FieldGetValueProcessor.ENVIRONMENT_VARIABLE_PROCESSOR);
        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.TRANSFORM_TASK.getCode(), FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR);
        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.REQUEST_PARAM.getCode(), FieldGetValueProcessor.REQUEST_PARAM_VALUE_PROCESSOR);
    }

    /**
     * 按任务侧目标入参规则解析目标请求数据（不带ServerApiDataExchange上下文）。
     * <p>
     * 委托给带exchange参数的重载方法，exchange传入null
     *
     * @param targetParamRuleSchema 任务侧目标入参规则定义JSON字符串
     * @param requestDataParam      请求数据参数实体类
     * @param invocation            任务RPC调用上下文
     * @return 目标API请求数据
     */
    @Override
    public Map<String, Object> resolveTargetRequestData(String targetParamRuleSchema, RequestDataParam requestDataParam, TaskRpcInvocation invocation) {
        return resolveTargetRequestData(targetParamRuleSchema, requestDataParam, invocation, null);
    }

    /**
     * 按任务侧目标入参规则解析目标请求数据（带ServerApiDataExchange上下文）。
     * <p>
     * 解析目标入参规则定义，根据字段定义的数据源类型（环境变量、转换任务、请求参数等）
     * 从不同来源获取字段值，生成调用目标API所需的请求数据，支持嵌套对象递归处理。
     * 当exchange不为null时，利用其属性缓存环境变量Map以避免同一请求内重复查询。
     *
     * @param targetParamRuleSchema 任务侧目标入参规则定义JSON字符串
     * @param requestDataParam      请求数据参数实体类
     * @param invocation            任务RPC调用上下文
     * @param exchange              服务端API数据交换上下文，用于请求级缓存；可为null
     * @return 目标API请求数据
     */
    @Override
    public Map<String, Object> resolveTargetRequestData(String targetParamRuleSchema,
                                                        RequestDataParam requestDataParam,
                                                        TaskRpcInvocation invocation,
                                                        ServerApiDataExchange exchange) {
        // 解析目标入参规则定义，生成目标API请求数据。
        RequestSchemaDefinition schema = parseRequestSchema(targetParamRuleSchema);
        Map<String, Object> result = new HashMap<>();
        TransformTask transformTask = invocation.getTransformTask();

        // 获取并缓存目标应用的环境变量
        Map<String, EnvironmentVariable> environmentVariableMap = resolveEnvironmentVariableMap(transformTask, exchange);

        Map<String, Object> requestDataParamMap = DataMappingRequestResolver.OBJECT_MAPPER.convertValue(
                requestDataParam, MAP_TYPE_REFERENCE);
        // 处理顶层字段（支持嵌套对象）
        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();

            // 处理字段值，支持嵌套结构
            Object value = processField(fieldName, fieldDef, requestDataParamMap, environmentVariableMap, invocation);
            if (value != null || fieldDef.isRequired()) {
                result.put(fieldName, value);
            }
        }

        return result;
    }

    @SuppressWarnings("unchecked")
    private Map<String, EnvironmentVariable> resolveEnvironmentVariableMap(TransformTask transformTask,
                                                                           ServerApiDataExchange exchange) {
        String targetAppId = transformTask.getTargetAppId();
        if (exchange == null) {
            return loadEnvironmentVariableMap(targetAppId);
        }
        Map<String, Map<String, EnvironmentVariable>> cache =
                (Map<String, Map<String, EnvironmentVariable>>) exchange.getAttributes()
                        .computeIfAbsent(GatewayConstant.GATEWAY_TARGET_ENVIRONMENT_VARIABLE_CACHE,
                                ignored -> new ConcurrentHashMap<String, Map<String, EnvironmentVariable>>());
        return cache.computeIfAbsent(targetAppId, this::loadEnvironmentVariableMap);
    }

    private Map<String, EnvironmentVariable> loadEnvironmentVariableMap(String targetAppId) {
        List<EnvironmentVariable> environmentVariableList = environmentVariableRepository.listByAppId(targetAppId);
        return environmentVariableList.stream()
                .collect(Collectors.toMap(EnvironmentVariable::getVariableKey, Function.identity(), (k1, k2) -> k2));
    }

    /**
     * 按请求结构解析定义提取源API真实业务请求数据。
     * <p>
     * 未配置请求结构解析时，默认使用完整源请求数据；配置后优先提取
     * {@link RequestSchemaRoleEnum#REQUEST_DATA} 标记的字段作为真实请求数据。
     *
     * @param requestDataSchema 请求结构解析定义JSON字符串
     * @param data              已解析的源请求数据
     * @return 请求Body数据对象，包含body内容和类型信息
     */
    @Override
    public RequestBodyData resolveSourceRequestData(String requestDataSchema, Map<String, Object> data) {
        if (StringUtils.isBlank(requestDataSchema)) {
            return RequestBodyDataResolver.normalizeBody(data, SchemaFieldTypeEnum.JSON);
        }
        // 解析请求数据定义
        RequestSchemaDefinition schema = parseRequestSchema(requestDataSchema);
        if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(schema.getXRole())) {
            return RequestBodyDataResolver.normalizeBody(data, schema.getType());
        }

        // 查找并处理REQUEST_DATA角色的字段（实际请求体数据）
        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();

            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(fieldDef.getXRole())) {
                Object fieldValue = data.get(fieldName);

                // 校验必填字段
                if (fieldDef.isRequired()) {
                    ArgumentAssert.notNull(fieldValue, "请求数据字段【{}】不能为空", fieldName);
                }

                return RequestBodyDataResolver.normalizeBody(fieldValue, fieldDef.getType());
            }
        }

        return RequestBodyDataResolver.of(null, null);
    }

    /**
     * 按目标API请求结构定义，将字段映射后的业务数据放回 REQUEST_DATA 节点。
     */
    @Override
    public RequestBodyData resolveTargetRequestBody(String requestDataSchema, Object data) {
        if (StringUtils.isBlank(requestDataSchema)) {
            return RequestBodyDataResolver.normalizeBody(data, inferBodyType(data));
        }

        RequestSchemaDefinition schema = parseRequestSchema(requestDataSchema);
        Object body = wrapRequestData(schema, data);
        return RequestBodyDataResolver.normalizeBody(body, schema.getType());
    }

    private Object wrapRequestData(RequestSchemaDefinition schema, Object data) {
        if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(schema.getXRole())) {
            return data;
        }

        Map<String, Object> result = new HashMap<>();
        Map<String, RequestSchemaDefinition> properties = schema.getProperties();
        if (properties == null) {
            return result;
        }

        for (Map.Entry<String, RequestSchemaDefinition> entry : properties.entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();
            result.put(fieldName, wrapRequestField(fieldDef, data));
        }
        return result;
    }

    private Object wrapRequestField(RequestSchemaDefinition fieldDef, Object data) {
        if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(fieldDef.getXRole())) {
            return data;
        }
        if (fieldDef.getType() != null && fieldDef.getType().isObject()) {
            return wrapRequestData(fieldDef, data);
        }
        return null;
    }

    /**
     * 按响应结构解析定义提取真实业务响应数据。
     * <p>
     * 未配置响应结构解析时，默认使用完整响应数据；配置后优先提取
     * {@link ResponseDataSchemaRoleEnum#RESPONSE_DATA} 标记的字段作为真实响应数据。
     *
     * @param responseDataSchema 响应结构解析定义JSON字符串
     * @param data               响应模型解析得到的真实响应数据
     * @return 响应Body数据对象，包含body内容和类型信息
     */
    @Override
    public RequestBodyData resolveResponseData(String responseDataSchema, Object data) {
        if (StringUtils.isBlank(responseDataSchema)) {
            return RequestBodyDataResolver.normalizeBody(data, inferBodyType(data));
        }
        ResponseSchemaDefinition schema = parseResponseSchema(responseDataSchema);
        if (ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode().equals(schema.getXRole())) {
            if (schema.isRequired()) {
                ArgumentAssert.notNull(data, "响应数据不能为空");
            }
            return RequestBodyDataResolver.normalizeBody(data, schema.getType());
        }

        Map<String, ResponseSchemaDefinition> properties = schema.getProperties();
        if (properties != null) {
            for (Map.Entry<String, ResponseSchemaDefinition> entry : properties.entrySet()) {
                String fieldName = entry.getKey();
                ResponseSchemaDefinition fieldDef = entry.getValue();
                if (ResponseDataSchemaRoleEnum.RESPONSE_DATA.getCode().equals(fieldDef.getXRole())) {
                    Object fieldValue = null;
                    if (data instanceof Map<?, ?> map) {
                        fieldValue = map.get(fieldName);
                    }
                    if (fieldDef.isRequired()) {
                        ArgumentAssert.notNull(fieldValue, "响应数据字段【{}】不能为空", fieldName);
                    }
                    return RequestBodyDataResolver.normalizeBody(fieldValue, fieldDef.getType());
                }
            }
        }
        throw new IllegalArgumentException("响应结构解析未标记 x-role=response_data");
    }

    private SchemaFieldTypeEnum inferBodyType(Object data) {
        if (data instanceof Collection<?>) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        if (data instanceof String text && text.stripLeading().startsWith("[")) {
            return SchemaFieldTypeEnum.JSON_ARRAY;
        }
        return SchemaFieldTypeEnum.JSON;
    }

    /**
     * 处理单个字段，支持递归处理嵌套对象
     * <p>
     * 根据字段定义的数据源类型，从不同的来源获取字段值：
     * <ul>
     *   <li>OBJECT类型：递归处理嵌套对象</li>
     *   <li>ENVIRONMENT_VARIABLE：从环境变量Map获取</li>
     *   <li>TRANSFORM_TASK：从转换任务获取</li>
     *   <li>REQUEST_PARAM：从请求参数获取</li>
     * </ul>
     *
     * @param fieldName              字段名称
     * @param fieldDef               字段定义
     * @param requestDataParamMap    请求参数Map
     * @param environmentVariableMap 环境变量Map
     * @param invocation             任务RPC调用上下文
     * @return 处理后的字段值
     */
    @SuppressWarnings("unchecked")
    private Object processField(String fieldName, RequestSchemaDefinition fieldDef, Map<String, Object> requestDataParamMap, Map<String, EnvironmentVariable> environmentVariableMap, TaskRpcInvocation invocation) {
        // 处理嵌套对象：递归处理
        if (fieldDef.getType().isObject()) {
            return processNestedObject(fieldDef, requestDataParamMap, environmentVariableMap, invocation);
        }

        String datasource = fieldDef.getDatasource();

        // 验证必填字段的数据源
        if (fieldDef.isRequired() && StringUtils.isEmpty(datasource)) {
            log.error("必填字段 {} 的数据源不能为空", fieldName);
            throw new IllegalArgumentException("必填字段 " + fieldName + " 的数据源不能为空");
        }

        if (StringUtils.isEmpty(datasource)) {
            return null;
        }

        // 获取数据源枚举
        RequestSchemaDatasourceEnum datasourceEnum = RequestSchemaDatasourceEnum.get(datasource);
        if (datasourceEnum == null) {
            log.error("字段 {} 的数据来源参数不合法: {}", fieldName, datasource);
            throw new IllegalArgumentException("字段数据来源参数不合法");
        }

        // 获取字段值处理器
        FieldGetValueProcessor fieldGetValueProcessor = fieldGetValueProcessorMap.get(datasourceEnum.getCode());
        if (fieldGetValueProcessor == null) {
            log.error("未找到数据源 {} 的字段值处理器", datasourceEnum.getCode());
            throw new IllegalArgumentException("未找到匹配的字段值处理器");
        }

        // 根据数据源类型获取值
        try {
            Object value = switch (datasourceEnum) {
                case ENVIRONMENT_VARIABLE -> fieldGetValueProcessor.process(fieldName, environmentVariableMap);
                case TRANSFORM_TASK -> fieldGetValueProcessor.process(fieldName, invocation.getRpcRequest());
                case REQUEST_PARAM -> fieldGetValueProcessor.process(fieldName, requestDataParamMap);
            };

            log.debug("处理字段 {}，数据源: {}, 值: {}", fieldName, datasource, value);
            return value;
        } catch (Exception e) {
            log.error("处理字段 {} 时发生异常", fieldName, e);
            throw new RuntimeException("处理字段值时发生异常", e);
        }
    }

    /**
     * 处理嵌套对象类型的字段
     * <p>
     * 递归处理嵌套对象的所有子字段，支持多层嵌套结构
     *
     * @param fieldDef               字段定义（OBJECT类型）
     * @param requestDataParamMap    请求参数Map
     * @param environmentVariableMap 环境变量Map
     * @param invocation             任务RPC调用上下文
     * @return 嵌套对象的Map结构
     */
    private Map<String, Object> processNestedObject(RequestSchemaDefinition fieldDef, Map<String, Object> requestDataParamMap, Map<String, EnvironmentVariable> environmentVariableMap, TaskRpcInvocation invocation) {
        Map<String, Object> nestedObject = new HashMap<>();
        Map<String, RequestSchemaDefinition> properties = fieldDef.getProperties();

        if (properties != null) {
            for (Map.Entry<String, RequestSchemaDefinition> nestedEntry : properties.entrySet()) {
                String nestedFieldName = nestedEntry.getKey();
                RequestSchemaDefinition nestedFieldDef = nestedEntry.getValue();
                // 递归处理嵌套字段
                Object nestedValue = processField(nestedFieldName, nestedFieldDef, requestDataParamMap, environmentVariableMap, invocation);
                if (nestedValue != null || nestedFieldDef.isRequired()) {
                    nestedObject.put(nestedFieldName, nestedValue);
                }
            }
        }

        return nestedObject;
    }

    /**
     * 按响应模型解析定义解析统一响应结果。
     * <p>
     * 根据响应模型解析定义，从目标响应包中提取状态码、消息、错误码、错误信息和结果数据，
     * 构建统一的R结果对象
     *
     * @param responseResultSchema 响应模型解析定义
     * @param data                 响应数据Map
     * @return 统一的结果对象R
     */
    @Override
    public R resolveResponseModel(String responseResultSchema, Map<String, Object> data) {
        // 如果没有Schema定义，直接返回成功结果
        if (StringUtils.isEmpty(responseResultSchema)) {
            return R.success(data);
        }

        ResponseSchemaDefinition schema = parseResponseSchema(responseResultSchema);
        R result = new R<>();

        // 根据Schema定义提取响应字段
        for (Map.Entry<String, ResponseSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            ResponseSchemaDefinition fieldDef = entry.getValue();
            String xRole = fieldDef.getXRole();
            ResponseSchemaRoleEnum roleEnum = ResponseSchemaRoleEnum.get(xRole);

            // 验证角色类型是否存在
            ArgumentAssert.notNull(roleEnum, "响应结构定义字段类型【{}】不存在", xRole);

            // 获取对应的处理器并执行处理
            FieldProcessor processor = responseProcessorMap.get(xRole);
            if (processor != null) {
                processor.process(result, fieldName, fieldDef, data);
            }
        }

        if (result.isSuccess()) {
            return result;
        }

        // 设置错误码（如果为空）
        if (StringUtils.isEmpty(result.getErrorCode())) {
            result.setErrorCode(String.valueOf(result.getCode()));
        }

        // 设置错误信息（如果为空）
        if (StringUtils.isEmpty(result.getErrorMessage())) {
            result.setErrorMessage(result.getMessage());
        }
        return result;
    }

    /**
     * 返回解析器名称
     *
     * @return "general"
     */
    @Override
    public String named() {
        return "general";
    }

    /**
     * 解析请求数据定义为RequestSchemaDefinition对象（带本地缓存）
     *
     * @param schemaDefinition Schema定义JSON字符串
     * @return RequestSchemaDefinition对象
     */
    private RequestSchemaDefinition parseRequestSchema(String schemaDefinition) {
        String cacheKey = cacheKey(schemaDefinition);
        return requestSchemaCache.computeIfAbsent(cacheKey,
                key -> JsonUtils.getJson().toJavaObject(schemaDefinition, RequestSchemaDefinition.class));
    }

    /**
     * 解析响应数据定义为ResponseSchemaDefinition对象（带本地缓存）
     *
     * @param schemaDefinition Schema定义JSON字符串
     * @return ResponseSchemaDefinition对象
     */
    private ResponseSchemaDefinition parseResponseSchema(String schemaDefinition) {
        String cacheKey = cacheKey(schemaDefinition);
        return responseSchemaCache.computeIfAbsent(cacheKey,
                key -> JsonUtils.getJson().toJavaObject(schemaDefinition, ResponseSchemaDefinition.class));
    }

    /**
     * 生成缓存key：使用Schema定义内容的SHA-256摘要，避免hashCode碰撞导致不同Schema复用同一缓存值。
     */
    private String cacheKey(String schemaDefinition) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(schemaDefinition.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256摘要算法不可用", e);
        }
    }
}
