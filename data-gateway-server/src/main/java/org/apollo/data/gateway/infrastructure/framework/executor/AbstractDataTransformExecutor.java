package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.net.url.UrlBuilder;
import com.github.sparkzxl.core.json.impl.jackson.JacksonImpl;
import com.google.common.collect.Lists;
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
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.HeaderData;
import org.apollo.gateway.common.entity.ResponseFieldData;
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
 * 数据转换执行器抽象基类，提供字段映射、加密解密、Schema处理等通用能力的模板方法。
 * <p>
 * 该抽象类定义了数据转换执行过程中的公共逻辑，包括：
 * <ul>
 *     <li>构建基础任务请求数据（目标应用、目标API、请求头、URL等）</li>
 *     <li>设置请求体的不同格式（原始、解密、映射后、重新加密）</li>
 *     <li>基于字段映射关系的请求体转换（JSON对象/数组）</li>
 *     <li>加密处理及响应字段转换</li>
 *     <li>请求级别的缓存管理（避免重复查询应用和API数据）</li>
 * </ul>
 * 子类只需实现 {@link DataTransformExecutor} 接口定义的转换逻辑即可。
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
     * 构建基础任务请求数据，包含目标应用查询、目标API查询、URL构建、请求头设置等通用逻辑。
     * <p>
     * 从exchange中获取源请求参数，结合转换任务配置查询目标应用和API信息，
     * 构建包含目标URL、HTTP方法、请求头等完整信息的任务请求数据对象。
     *
     * @param exchange      服务端API数据交换对象，包含源请求参数
     * @param transformTask 数据转换任务配置，包含目标应用ID、目标模型编码等信息
     * @return 构建完成的任务请求数据对象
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
     * 构建API请求URL。如果API路径已经是完整URL（以http或https开头），则直接返回；
     * 否则将服务端点与API路径拼接成完整URL。
     *
     * @param endpoint 目标服务端点URL
     * @param apiPath  API路径，可能是相对路径或完整URL
     * @return 拼接后的完整API请求URL
     */
    protected String buildApiUrl(String endpoint, String apiPath) {
        if (Strings.CS.startsWithAny(apiPath, StrPool.HTTP, StrPool.HTTPS)) {
            return apiPath;
        }
        return UrlBuilder.of(endpoint)
                .addPath(apiPath)
                .build();
    }

    /**
     * 获取或加载目标应用数据，优先从请求级缓存中获取，缓存未命中则查询仓储并写入缓存。
     *
     * @param exchange    服务端API数据交换对象，用于获取请求级缓存
     * @param targetAppId 目标应用ID
     * @return 目标应用数据信息
     */
    protected ApplicationData getOrLoadTargetApplicationData(ServerApiDataExchange exchange, String targetAppId) {
        Map<String, ApplicationData> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_TARGET_APPLICATION_DATA_CACHE);
        return cache.computeIfAbsent(targetAppId, applicationRepository::getApplicationDataByAppId);
    }

    /**
     * 获取或加载目标API数据，优先从请求级缓存中获取，缓存未命中则查询仓储并写入缓存。
     * 缓存键格式为 appId:modelCode。
     *
     * @param exchange        服务端API数据交换对象，用于获取请求级缓存
     * @param targetAppId     目标应用ID
     * @param targetModelCode 目标API模型编码
     * @return 目标API数据信息
     */
    protected ApiData getOrLoadTargetApiData(ServerApiDataExchange exchange, String targetAppId, String targetModelCode) {
        Map<String, ApiData> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_TARGET_API_DATA_CACHE);
        String cacheKey = targetAppId + ":" + targetModelCode;
        return cache.computeIfAbsent(cacheKey, key -> apiRepository.getApiDataByModelCode(targetAppId, targetModelCode));
    }

    /**
     * 获取请求级别的缓存Map，用于在同一次请求中避免重复查询数据。
     * 如果指定属性名的缓存不存在，则自动创建并存储到exchange属性中。
     *
     * @param exchange      服务端API数据交换对象
     * @param attributeName 缓存属性名称
     * @param <T>           缓存值的类型
     * @return 请求级缓存Map
     */
    @SuppressWarnings("unchecked")
    protected <T> Map<String, T> getRequestScopedCache(ServerApiDataExchange exchange, String attributeName) {
        return (Map<String, T>) exchange.getAttributes()
                .computeIfAbsent(attributeName, key -> new ConcurrentHashMap<String, T>());
    }

    /**
     * 将API定义的请求头批量添加到任务请求数据中。
     *
     * @param requestData 任务请求数据对象
     * @param headers     API请求头定义集合，包含请求头键值对
     */
    protected void addApiHeaders(TaskRequest requestData, List<HeaderData> headers) {
        if (CollectionUtils.isNotEmpty(headers)) {
            for (HeaderData apiHeader : headers) {
                requestData.addHeader(apiHeader.getHeaderKey(), apiHeader.getHeaderValue());
            }
        }
    }

    /**
     * 设置请求体的不同角色格式，包括原始加密参数、解密后请求体、业务请求体和重新加密请求体。
     * <p>
     * 在透传模式下，所有角色格式使用相同的原始数据。如果转换任务配置了重新加密，
     * 则会额外生成RE_ENCRYPT角色的请求体。
     *
     * @param taskRequestData 任务请求数据对象，用于存储各角色格式的请求体
     * @param exchange        服务端API数据交换对象，包含源请求参数和解密后的请求体
     * @param transformTask   数据转换任务配置，包含是否需要重新加密等设置
     */
    protected void setupRequestBodyFormats(TaskRequest taskRequestData,
                                           ServerApiDataExchange exchange,
                                           TransformTask transformTask) {
        RequestBodyData sourceBody = getSourceRequestBody(exchange);
        RequestBodyData sourceDecryptBody = getSourceDecryptRequestBody(exchange, sourceBody);
        SchemaFieldTypeEnum bodyType = sourceBody.getBodyType();
        String encryptedParam = exchange.getRequestDataParam().getParam();
        Object decryptedBody = sourceBody.getBody();

        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL, encryptedParam, SchemaFieldTypeEnum.STRING);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL_DECRYPT,
                sourceDecryptBody.getBody(), sourceDecryptBody.getBodyType());
        setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, decryptedBody, bodyType);
        if (Boolean.TRUE.equals(transformTask.getRequestShouldReEncrypt())) {
            String encryptedData = encryptBody(decryptedBody, taskRequestData.getTargetApplicationData());
            setRequestBody(taskRequestData, TaskBodyRoleEnum.RE_ENCRYPT, encryptedData, SchemaFieldTypeEnum.STRING);
        }
    }

    /**
     * 从exchange中获取源请求体数据。
     * <p>
     * 从exchange属性中获取源请求数据，并校验请求和请求体不为空。
     *
     * @param exchange 服务端API数据交换对象
     * @return 源请求体数据
     */
    protected RequestBodyData getSourceRequestBody(ServerApiDataExchange exchange) {
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(request, "API请求数据不能为空");
        RequestBodyData requestBody = request.getBody();
        ArgumentAssert.notNull(requestBody, "请求体不能为空");
        return requestBody;
    }

    /**
     * 获取源请求解密后的完整请求体。
     * <p>
     * RequestDataMappingApiFilter 会把完整解密请求体放入 exchange attribute；
     * 当前 Request.body 可能已经被 Schema REQUEST_DATA 字段裁剪成业务 body。
     */
    protected RequestBodyData getSourceDecryptRequestBody(ServerApiDataExchange exchange, RequestBodyData fallbackBody) {
        Object decryptBody = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        if (decryptBody == null) {
            return fallbackBody;
        }
        SchemaFieldTypeEnum fallbackType = fallbackBody != null ? fallbackBody.getBodyType() : SchemaFieldTypeEnum.JSON;
        return RequestBodyDataResolver.normalizeBody(decryptBody, fallbackType);
    }

    /**
     * 设置任务请求中指定角色的请求体数据。
     *
     * @param taskRequestData 任务请求数据对象
     * @param role            请求体角色枚举（如原始、解密、业务体、重新加密等）
     * @param body            请求体数据内容
     * @param bodyType        请求体的数据类型（如JSON、STRING等）
     */
    protected void setRequestBody(TaskRequest taskRequestData,
                                  TaskBodyRoleEnum role,
                                  Object body,
                                  SchemaFieldTypeEnum bodyType) {
        taskRequestData.setBody(role, RequestBodyDataResolver.of(body, bodyType));
    }

    /**
     * 转换请求体数据，根据字段映射关系和Schema定义进行数据转换。
     * <p>
     * 当bodyType为null时返回空Map；否则委托给 {@link #transformJsonBody} 处理JSON类型数据。
     *
     * @param body                         原始请求体数据
     * @param bodyType                     请求体的数据类型枚举
     * @param fieldMappingList             字段映射关系集合，定义源字段到目标字段的映射规则
     * @param requestDataSchemaDefinition  请求数据的Schema定义，用于对转换后的数据进行Schema处理
     * @return 转换后的请求体数据对象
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
     * 转换JSON类型的请求体数据，支持JSON对象和JSON数组两种格式。
     * <p>
     * 处理流程：
     * <ol>
     *     <li>校验bodyType是否为JSON对象或数组类型，不支持则抛出异常</li>
     *     <li>将字段映射关系转换为数据字段映射列表</li>
     *     <li>根据是否有字段映射分别处理：无映射直接提取数据，有映射则按映射规则转换</li>
     *     <li>如果存在Schema定义，对转换后的数据进行Schema处理</li>
     * </ol>
     *
     * @param body                         原始请求体数据
     * @param bodyType                     请求体的数据类型枚举
     * @param fieldMappingList             字段映射关系集合
     * @param requestDataSchemaDefinition  请求数据的Schema定义
     * @return 转换后的请求体数据对象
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
                    ? RequestBodyDataResolver.convertBodyToMap(RequestBodyDataResolver.of(body, bodyType))
                    : RequestBodyDataResolver.convertBodyToMapList(RequestBodyDataResolver.of(body, bodyType));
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
        if (body instanceof String str) {
            return DataMappingRequestResolver.parseJsonToMap(str, dataFieldMappingList);
        }
        JsonNode jsonNode = OBJECT_MAPPER.valueToTree(body);
        return DataMappingRequestResolver.parseJsonToMap(jsonNode, dataFieldMappingList);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listBodyWithFields(Object body, List<DataFieldMapping> dataFieldMappingList) {
        if (body instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToList(jsonNode, dataFieldMappingList);
        }
        if (body instanceof List<?> list && list.stream().allMatch(Map.class::isInstance)) {
            return DataMappingRequestResolver.parseJsonToList((List<Map<String, Object>>) body, dataFieldMappingList);
        }
        if (body instanceof String str) {
            return DataMappingRequestResolver.parseJsonToList(str, dataFieldMappingList);
        }
        JsonNode jsonNode = OBJECT_MAPPER.valueToTree(body);
        return DataMappingRequestResolver.parseJsonToList(jsonNode, dataFieldMappingList);
    }

    /**
     * 对请求体数据进行加密处理。
     * <p>
     * 根据目标应用配置的加密类型获取对应的加密算法，校验加密参数后执行加密操作。
     *
     * @param bodyData              待加密的请求体数据
     * @param targetApplicationData 目标应用数据信息，包含加密密钥、加密类型等配置
     * @return 加密后的字符串
     */
    protected String encryptBody(Object bodyData, ApplicationData targetApplicationData) {
        CryptoContext context = CryptoContext.from(targetApplicationData);
        EncryptAlgorithm<String> algorithm = encryptAlgorithmFactory.getAlgorithm(targetApplicationData.getCryptoType());
        algorithm.validateForEncrypt(context);
        return algorithm.encrypt(bodyData, context);
    }


    /**
     * 将API响应字段定义列表转换为数据字段映射列表。
     * <p>
     * 遍历响应字段定义集合，将每个字段的编码、类型、路径、是否必填、默认值等信息
     * 映射为统一的 {@link DataFieldMapping} 对象。
     *
     * @param responseFieldList API响应字段定义集合
     * @return 转换后的数据字段映射列表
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
