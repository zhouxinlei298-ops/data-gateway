package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.net.url.UrlBuilder;
import cn.hutool.core.util.URLUtil;
import com.google.common.collect.Lists;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.gateway.common.constant.AppConstant;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.context.ResourceCleaner;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.entity.DataFieldMapping;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.Request;
import org.apollo.data.gateway.infrastructure.framework.entity.TaskRequest;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * description: 抽象数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-21 16:56:07
 */
@Slf4j
public abstract class AbstractDataTransformExecutor implements DataTransformExecutor, ResourceCleaner {

    /**
     * 声明ThreadLocal变量，用于存储当前线程的ApplicationData
     */
    private static final ThreadLocal<ApplicationData> CURRENT_APPLICATION_DATA = new ThreadLocal<>();

    /**
     * 加密算法单例：避免每次加密都创建新实例
     */
    private static final Sm4EncryptAlgorithm SM4_ENCRYPT_ALGORITHM = new Sm4EncryptAlgorithm();
    private static final RSAEncryptAlgorithm RSA_ENCRYPT_ALGORITHM = new RSAEncryptAlgorithm();

    @Autowired
    protected ApplicationRepository applicationRepository;
    @Autowired
    protected ApiRepository apiRepository;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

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

        ApplicationData targetApplicationData = applicationRepository.getApplicationDataByAppId(targetAppId);
        ApiData targetApiData = apiRepository.getApiDataByModelCode(targetAppId, targetModelCode);

        ArgumentAssert.notNull(targetApplicationData, "目标应用信息不存在，appId: {}", targetAppId);
        ArgumentAssert.notNull(targetApiData, "目标API信息不存在，appId: {}, modelCode: {}", targetAppId, targetModelCode);
        // 将applicationData存储到ThreadLocal中
        CURRENT_APPLICATION_DATA.set(targetApplicationData);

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
        if (StringUtils.startsWithAny(apiPath, StrPool.HTTP, StrPool.HTTPS)) {
            return apiPath;
        }
        return UrlBuilder.of(endpoint)
                .addPath(apiPath)
                .build();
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
     * 设置请求体的不同格式
     *
     * @param taskRequestData 任务请求数据
     * @param exchange        exchange
     */
    protected void setupRequestBodyFormats(TaskRequest taskRequestData,
                                           ServerApiDataExchange exchange) {
        Request request = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(request, "API请求数据不能为空");
        RequestBodyData requestBody = request.getBody();

        SchemaFieldTypeEnum bodyType = requestBody.getBodyType();
        String encryptedParam = exchange.getRequestDataParam().getParam();
        Object decryptedBody = requestBody.getBody();

        // 修复：通过this引用非静态方法
        this.setRequestBody(taskRequestData, TaskRequest::setOriginalBody, encryptedParam, bodyType);
        this.setRequestBody(taskRequestData, TaskRequest::setOriginalDecryptBody, decryptedBody, bodyType);
        this.setRequestBody(taskRequestData, TaskRequest::setBody, decryptedBody, bodyType);
        this.setRequestBody(taskRequestData, TaskRequest::setEncryptBody, encryptedParam, bodyType);
    }

    /**
     * 设置请求body
     *
     * @param taskRequestData 任务请求数据
     * @param setter          setter
     * @param body            body数据
     * @param bodyType        body类型枚举类
     */
    protected void setRequestBody(TaskRequest taskRequestData,
                                  BiConsumer<TaskRequest, RequestBodyData> setter,
                                  Object body,
                                  SchemaFieldTypeEnum bodyType) {
        RequestBodyData requestBodyData = new RequestBodyData();
        requestBodyData.setBody(body);
        requestBodyData.setBodyType(bodyType);
        setter.accept(taskRequestData, requestBodyData);
    }

    /**
     * 处理请求体数据，根据类型进行不同的处理
     *
     * @param body             body 数据
     * @param bodyType         body类型枚举类
     * @param fieldMappingList 字段映射关系集合
     * @param schemaDefinition Schema定义
     * @return Map<String, Object>
     */
    protected Object processRequestBody(Object body,
                                        SchemaFieldTypeEnum bodyType,
                                        List<FieldMapping> fieldMappingList,
                                        String schemaDefinition) {
        if (bodyType == null) {
            return Collections.emptyMap();
        }
        return processJsonBody(body, bodyType, fieldMappingList, schemaDefinition);
    }

    /**
     * 处理JSON类型的请求体
     *
     * @param body             body 数据
     * @param fieldMappingList 字段映射关系集合
     * @param schemaDefinition Schema定义
     * @return Object
     */
    private Object processJsonBody(Object body, SchemaFieldTypeEnum bodyType, List<FieldMapping> fieldMappingList, String schemaDefinition) {
        String jsonBody = convertToJsonString(body);
        // 转换字段映射配置
        List<DataFieldMapping> dataFieldMappingList = getDataFieldMappingList(fieldMappingList);

        Object resultData;
        if (bodyType.equals(SchemaFieldTypeEnum.JSON) || bodyType.equals(SchemaFieldTypeEnum.OBJECT)) {
            // 应用字段映射
            resultData = Collections.emptyMap();
            if (CollectionUtils.isNotEmpty(dataFieldMappingList)) {
                resultData = DataMappingRequestResolver.parseJsonToMap(jsonBody, dataFieldMappingList);
            }
        } else if (bodyType.equals(SchemaFieldTypeEnum.JSON_ARRAY)) {
            resultData = new ArrayList<>();
            if (CollectionUtils.isNotEmpty(dataFieldMappingList)) {
                resultData = DataMappingRequestResolver.parseJsonToList(jsonBody, dataFieldMappingList);
            }
        } else {
            log.info("不支持的请求体类型: {}", bodyType);
            ExceptionAssert.argumentError("暂时不支持的请求体类型: " + bodyType);
            return Collections.emptyMap();
        }

        // 应用Schema定义
        if (StringUtils.isNotEmpty(schemaDefinition)) {
            return dataSchemaDefinitionResolver.processJsonData(schemaDefinition, resultData);
        } else {
            return resultData;
        }
    }


    /**
     * 将对象转换为JSON字符串，处理可能的双重转义问题
     *
     * @param body body 数据
     * @return String
     */
    protected String convertToJsonString(Object body) {
        String jsonBody;
        if (body instanceof String) {
            jsonBody = (String) body;
            // 处理可能的双重转义
            if (jsonBody.startsWith("\"") && jsonBody.endsWith("\"")) {
                jsonBody = jsonBody.substring(1, jsonBody.length() - 1);
                // 替换转义的引号
                jsonBody = jsonBody.replace("\\\"", "\"");
            }
        } else {
            jsonBody = JsonUtils.getJson().toJson(body);
        }
        return jsonBody;
    }

    /**
     * 对请求体进行加密处理
     * <p>
     * 使用单例加密算法，避免重复创建实例
     *
     * @param bodyData              body数据
     * @param targetApplicationData 目标应用数据信息
     * @return 加密后的字符串
     */
    protected String encryptBody(Object bodyData, ApplicationData targetApplicationData) {
        String cryptoType = targetApplicationData.getCryptoType();
        EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);
        ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");

        // 根据加密类型选择对应的单例算法实例
        switch (encryptTypeEnum) {
            case SM4:
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoIv(), "加密向量不能为空");
                return SM4_ENCRYPT_ALGORITHM.encrypt(bodyData,
                        targetApplicationData.getCryptoAlgorithmName(),
                        targetApplicationData.getCryptoKey(),
                        targetApplicationData.getCryptoIv(),
                        targetApplicationData.getPublicKey(),
                        targetApplicationData.getPrivateKey());
            case RSA:
                ArgumentAssert.notEmpty(targetApplicationData.getPublicKey(), "RSA公钥不能为空");
                return RSA_ENCRYPT_ALGORITHM.encrypt(bodyData,
                        targetApplicationData.getCryptoAlgorithmName(),
                        targetApplicationData.getCryptoKey(),
                        targetApplicationData.getCryptoIv(),
                        targetApplicationData.getPublicKey(),
                        targetApplicationData.getPrivateKey());
            default:
                throw new IllegalArgumentException("不支持的加密类型: " + encryptTypeEnum);
        }
    }

    /**
     * 请求字段转换RequestFieldMapping
     *
     * @param fieldMappingList 字段映射关系集合
     * @return List<RequestFieldMapping>
     */
    protected List<DataFieldMapping> getDataFieldMappingList(List<FieldMapping> fieldMappingList) {
        List<DataFieldMapping> dataFieldMappingList = Lists.newArrayList();
        for (FieldMapping fieldMapping : fieldMappingList) {
            DataFieldMapping dataFieldMapping = new DataFieldMapping();
            ApiRequestField targetField = fieldMapping.getTargetField();
            ApiRequestField sourceField = fieldMapping.getSourceField();
            dataFieldMapping.setParamCode(targetField.getFieldCode());
            dataFieldMapping.setParamType(targetField.getFieldType());
            dataFieldMapping.setRequired(targetField.getRequired());
            dataFieldMapping.setParamPath(sourceField.getFieldPath());
            dataFieldMapping.setDefaultValue(targetField.getDefaultValue());
            dataFieldMappingList.add(dataFieldMapping);
        }
        return dataFieldMappingList;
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
            DataFieldMapping dataFieldMapping = new DataFieldMapping();
            dataFieldMapping.setParamCode(responseField.getFieldCode());
            dataFieldMapping.setParamType(responseField.getFieldType());
            dataFieldMapping.setParamPath(responseField.getFieldPath());
            dataFieldMapping.setRequired(responseField.getRequired());
            dataFieldMapping.setDefaultValue(responseField.getDefaultValue());
            dataFieldMappingList.add(dataFieldMapping);
        }
        return dataFieldMappingList;
    }

    /**
     * 获取当前线程的ApplicationData
     */
    protected ApplicationData getCurrentApplicationData() {
        return CURRENT_APPLICATION_DATA.get();
    }

    @Override
    public void cleanup() {
        CURRENT_APPLICATION_DATA.remove();
    }
}
