package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.net.url.UrlBuilder;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import com.google.common.collect.Lists;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.infrastructure.framework.transfer.DataFieldMappingTransfer;
import org.apollo.gateway.common.constant.AppConstant;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.CryptoContext;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithmFactory;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.entity.ResponseFieldData;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.ExceptionAssert;
import com.github.sparkzxl.core.util.StrPool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * description: 抽象数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-21 16:56:07
 */
@Slf4j
public abstract class AbstractDataTransformExecutor implements DataTransformExecutor {

    private static final ObjectMapper OBJECT_MAPPER = new JacksonImpl().objectMapper;

    @Autowired
    protected ApplicationRepository applicationRepository;
    @Autowired
    protected ApiRepository apiRepository;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;
    @Autowired
    private EncryptAlgorithmFactory encryptAlgorithmFactory;

    /**
     * 构建基础请求数据，包含通用逻辑
     *
     * @param exchange      exchange
     * @param transformTask 数据转换任务表
     * @return TaskRequestData
     */
    protected TaskRequest buildBaseTaskRequestData(ServerApiDataExchange exchange, TransformTask transformTask) {
        // 获取请求数据
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(request, "API请求数据不能为空");

        // 构建基础任务请求数据
        TaskRequest taskRequestData = new TaskRequest();
        taskRequestData.setTransformTask(transformTask);

        // 获取目标API信息
        String targetAppId = transformTask.getTargetAppId();
        String targetModelCode = transformTask.getTargetModelCode();

        ApplicationData targetApplicationData = getOrLoadTargetApplicationData(exchange, targetAppId);
        ApiData targetApiData = getOrLoadTargetApiData(exchange, targetAppId, targetModelCode);

        ArgumentAssert.notNull(targetApplicationData, "目标应用信息不存在，appId: {}", targetAppId);
        ArgumentAssert.notNull(targetApiData, "目标API信息不存在，appId: {}, modelCode: {}", targetAppId, targetModelCode);

        // 设置API请求信息
        taskRequestData.setTargetApiData(targetApiData);
        taskRequestData.setTargetApplicationData(targetApplicationData);
        taskRequestData.setUrl(buildApiUrl(targetApplicationData.getEndpoint(), targetApiData.getApiPath()));
        taskRequestData.setMethod(HttpMethod.valueOf(targetApiData.getRequestMethod()));

        // 设置请求头
        taskRequestData.addHeader(AppConstant.APP_ID, targetAppId);
        addApiHeaders(taskRequestData, targetApiData.getHeaders());
        return taskRequestData;
    }

    /**
     * 构建API请求URL
     *
     * @param endpoint 服务端点URL
     * @param apiPath  API路径
     * @return String
     */
    protected String buildApiUrl(String endpoint, String apiPath) {
        if (Strings.CS.startsWithAny(apiPath, StrPool.HTTP, StrPool.HTTPS)) {
            return apiPath;
        }
        return UrlBuilder.of(endpoint)
                .addPath(apiPath)
                .build();
    }

    protected ApplicationData getOrLoadTargetApplicationData(ServerApiDataExchange exchange, String targetAppId) {
        Map<String, ApplicationData> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_TARGET_APPLICATION_DATA_CACHE);
        return cache.computeIfAbsent(targetAppId, applicationRepository::getApplicationDataByAppId);
    }

    protected ApiData getOrLoadTargetApiData(ServerApiDataExchange exchange, String targetAppId, String targetModelCode) {
        Map<String, ApiData> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_TARGET_API_DATA_CACHE);
        String cacheKey = targetAppId + ":" + targetModelCode;
        return cache.computeIfAbsent(cacheKey, key -> apiRepository.getApiDataByModelCode(targetAppId, targetModelCode));
    }

    @SuppressWarnings("unchecked")
    protected <T> Map<String, T> getRequestScopedCache(ServerApiDataExchange exchange, String attributeName) {
        return (Map<String, T>) exchange.getAttributes()
                .computeIfAbsent(attributeName, key -> new ConcurrentHashMap<String, T>());
    }

    /**
     * 添加API定义的请求头
     *
     * @param requestData 请求数据
     * @param headers     API请求头定义集合
     */
    protected void addApiHeaders(TaskRequest requestData, List<HeaderData> headers) {
        if (CollectionUtils.isNotEmpty(headers)) {
            for (HeaderData apiHeader : headers) {
                requestData.addHeader(apiHeader.getHeaderKey(), apiHeader.getHeaderValue());
            }
        }
    }

    /**
     * 设置请求体的不同格式（透传模式，original/decrypt/body/encrypt 使用相同数据）
     *
     * @param taskRequestData 任务请求数据
     * @param exchange        exchange
     */
    protected void setupRequestBodyFormats(TaskRequest taskRequestData,
                                           ServerApiDataExchange exchange) {
        RequestBodyData sourceBody = getSourceRequestBody(exchange);
        SchemaFieldTypeEnum bodyType = sourceBody.getBodyType();
        String encryptedParam = exchange.getRequestDataParam().getParam();
        Object decryptedBody = sourceBody.getBody();

        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL, encryptedParam, bodyType);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL_DECRYPT, decryptedBody, bodyType);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, decryptedBody, bodyType);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.RE_ENCRYPT, encryptedParam, bodyType);
    }

    /**
     * 从 exchange 获取源请求体数据
     */
    protected RequestBodyData getSourceRequestBody(ServerApiDataExchange exchange) {
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(request, "API请求数据不能为空");
        RequestBodyData requestBody = request.getBody();
        ArgumentAssert.notNull(requestBody, "请求体不能为空");
        return requestBody;
    }

    /**
     * 设置请求body
     *
     * @param taskRequestData 任务请求数据
     * @param role            请求体角色
     * @param body            body数据
     * @param bodyType        body类型枚举类
     */
    protected void setRequestBody(TaskRequest taskRequestData,
                                  TaskBodyRoleEnum role,
                                  Object body,
                                  SchemaFieldTypeEnum bodyType) {
        RequestBodyData requestBodyData = new RequestBodyData();
        requestBodyData.setBody(body);
        requestBodyData.setBodyType(bodyType);
        taskRequestData.setBody(role, requestBodyData);
    }

    /**
     * 转换请求体数据，根据字段映射和Schema定义进行数据转换
     *
     * @param body             body 数据
     * @param bodyType         body类型枚举类
     * @param fieldMappingList 字段映射关系集合
     * @param requestDataSchemaDefinition 请求数据Schema定义
     * @return Object
     */
    protected Object transformRequestBody(Object body,
                                        SchemaFieldTypeEnum bodyType,
                                        List<FieldMapping> fieldMappingList,
                                        String requestDataSchemaDefinition) {
        if (bodyType == null) {
            return Collections.emptyMap();
        }
        return transformJsonBody(body, bodyType, fieldMappingList, requestDataSchemaDefinition);
    }

    /**
     * 转换JSON类型的请求体数据
     *
     * @param body             body 数据
     * @param bodyType         body类型枚举类
     * @param fieldMappingList 字段映射关系集合
     * @param requestDataSchemaDefinition 请求数据Schema定义
     * @return Object
     */
    private Object transformJsonBody(Object body, SchemaFieldTypeEnum bodyType, List<FieldMapping> fieldMappingList, String requestDataSchemaDefinition) {
        if (!bodyType.isJsonObject() && !bodyType.isJsonArray()) {
            log.warn("不支持的请求体类型: {}", bodyType);
            ExceptionAssert.argumentError("暂时不支持的请求体类型: " + bodyType);
            return Collections.emptyMap();
        }

        // 字段映射关系转换API字段映射
        List<DataFieldMapping> dataFieldMappingList = DataFieldMappingTransfer.INSTANCE.fieldMappingTransfer(fieldMappingList);
        Object resultData;

        if (CollectionUtils.isEmpty(dataFieldMappingList)) {
            resultData = bodyType.isJsonObject()
                    ? convertToMap(body)
                    : convertToList(body);
        } else {
            resultData = bodyType.isJsonObject()
                    ? mapBodyWithFields(body, dataFieldMappingList)
                    : listBodyWithFields(body, dataFieldMappingList);
        }

        if (StringUtils.isNotEmpty(requestDataSchemaDefinition)) {
            return dataSchemaDefinitionResolver.processJsonData(requestDataSchemaDefinition, resultData);
        }
        return resultData;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapBodyWithFields(Object body, List<DataFieldMapping> dataFieldMappingList) {
        if (body instanceof Map<?, ?> map) {
            return DataMappingRequestResolver.parseJsonToMap((Map<String, Object>) map, dataFieldMappingList);
        }
        if (body instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToMap(jsonNode, dataFieldMappingList);
        }
        String jsonBody = convertToJsonString(body);
        return DataMappingRequestResolver.parseJsonToMap(jsonBody, dataFieldMappingList);
    }

    private List<Map<String, Object>> listBodyWithFields(Object body, List<DataFieldMapping> dataFieldMappingList) {
        if (body instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToList(jsonNode, dataFieldMappingList);
        }
        if (body instanceof List<?>) {
            JsonNode jsonNode = OBJECT_MAPPER.valueToTree(body);
            return DataMappingRequestResolver.parseJsonToList(jsonNode, dataFieldMappingList);
        }
        String jsonBody = convertToJsonString(body);
        return DataMappingRequestResolver.parseJsonToList(jsonBody, dataFieldMappingList);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> convertToMap(Object body) {
        if (body instanceof Map) {
            return (Map<String, Object>) body;
        }
        String json = convertToJsonString(body);
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("转换JSON对象失败", e);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> convertToList(Object body) {
        if (body instanceof List) {
            return (List<Map<String, Object>>) body;
        }
        String json = convertToJsonString(body);
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (JsonProcessingException e) {
            throw new RuntimeException("转换JSON数组失败", e);
        }
    }


    /**
     * 将对象转换为JSON字符串，处理可能的双重转义问题
     *
     * @param body body 数据
     * @return String
     */
    protected String convertToJsonString(Object body) {
        if (body instanceof String str) {
            try {
                OBJECT_MAPPER.readTree(str);
                return str;
            } catch (JsonProcessingException e) {
                return JsonUtils.getJson().toJson(body);
            }
        }
        return JsonUtils.getJson().toJson(body);
    }

    /**
     * 对请求体进行加密处理
     *
     * @param bodyData              body数据
     * @param targetApplicationData 目标应用数据信息
     * @return 加密后的字符串
     */
    protected String encryptBody(Object bodyData, ApplicationData targetApplicationData) {
        CryptoContext context = CryptoContext.from(targetApplicationData);
        EncryptAlgorithm<String> algorithm = encryptAlgorithmFactory.getAlgorithm(targetApplicationData.getCryptoType());
        algorithm.validateForEncrypt(context);
        return algorithm.encrypt(bodyData, context);
    }


    /**
     * 响应字段转换RequestFieldMapping
     *
     * @param responseFieldList API响应字段定义集合
     * @return List<RequestFieldMapping>
     */
    protected List<DataFieldMapping> responseFieldToDataFieldMappingList(List<ResponseFieldData> responseFieldList) {
        List<DataFieldMapping> dataFieldMappingList = Lists.newArrayList();
        for (ResponseFieldData responseField : responseFieldList) {
            dataFieldMappingList.add(DataFieldMapping.builder()
                    .paramCode(responseField.getFieldCode())
                    .paramType(responseField.getFieldType())
                    .paramPath(responseField.getFieldPath())
                    .required(responseField.getRequired())
                    .defaultValue(responseField.getDefaultValue())
                    .build());
        }
        return dataFieldMappingList;
    }

}
