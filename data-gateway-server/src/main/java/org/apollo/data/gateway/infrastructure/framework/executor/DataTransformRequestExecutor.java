package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.net.url.UrlBuilder;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.constant.AppConstant;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.domain.repository.api.ApiRepository;
import org.apollo.data.gateway.domain.repository.application.ApplicationRepository;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiHeader;
import org.apollo.data.gateway.infrastructure.entity.api.ApiRequestField;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.encrypt.EncryptTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.encrypt.RSAEncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.encrypt.Sm4EncryptAlgorithm;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataSchemaDefinitionResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.jetbrains.annotations.NotNull;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.ExceptionAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * description: 请求数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformRequestExecutor implements DataTransformExecutor {

    @Autowired
    private ApplicationRepository applicationRepository;
    @Autowired
    private ApiRepository apiRepository;
    @Autowired
    private FieldMappingRepository fieldMappingRepository;
    @Autowired
    private DataSchemaDefinitionResolver dataSchemaDefinitionResolver;

    @Override
    public TaskRequestData transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        RequestData requestData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        // 构建目标请求数据
        TaskRequestData taskRequestData = new TaskRequestData();
        taskRequestData.setTransformTask(transformTask);
        String targetAppId = transformTask.getTargetAppId();
        String targetModelCode = transformTask.getTargetModelCode();
        ApplicationData targetApplicationData = applicationRepository.getByAppId(targetAppId);
        ApiData targetApiData = apiRepository.getApiDataByModelCode(targetAppId, targetModelCode);
        taskRequestData.setApiData(targetApiData);
        String apiUrl = UrlBuilder.of(targetApplicationData.getEndpoint()).addPath(targetApiData.getApiPath()).build();
        taskRequestData.setUrl(apiUrl);
        taskRequestData.setMethod(HttpMethod.resolve(targetApiData.getRequestMethod()));
        taskRequestData.addHeader(AppConstant.APP_ID, targetAppId);
        List<ApiHeader> apiHeaderList = targetApiData.getHeaders();
        for (ApiHeader apiHeader : apiHeaderList) {
            taskRequestData.addHeader(apiHeader.getHeaderName(), apiHeader.getHeaderValue());
        }
        Long mappingId = transformTask.getRequestMappingId();
        List<FieldMapping> fieldMappingList = fieldMappingRepository.listByMappingId(mappingId);
        ArgumentAssert.notNull(fieldMappingList, "字段映射关系为空,请联系管理员");
        RequestBodyData requestBodyData = requestData.getBody();
        List<RequestFieldMapping> requestFieldMappingList = getRequestFieldMappingList(fieldMappingList);
        Object body = requestBodyData.getBody();
        SchemaFieldTypeEnum bodyType = requestBodyData.getBodyType();
        Map<String, Object> bodyDataMap = Maps.newHashMap();
        String schemaDefinition = Opt.ofNullable(targetApiData).map(ApiData::getRequestSchemaDefinition).orElse("");
        if (SchemaFieldTypeEnum.JSON.equals(bodyType) || SchemaFieldTypeEnum.JSON_ARRAY.equals(bodyType) || SchemaFieldTypeEnum.OBJECT.equals(bodyType)) {
            Map<String, Object> resultDataMap = Maps.newHashMap();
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
            if (CollectionUtils.isNotEmpty(requestFieldMappingList)) {
                resultDataMap = DataMappingRequestResolver.parseJsonToMap(jsonBody, requestFieldMappingList);
            }
            if (StringUtils.isNotEmpty(schemaDefinition)) {
                bodyDataMap = dataSchemaDefinitionResolver.processJsonData(schemaDefinition, resultDataMap);
            } else {
                bodyDataMap = resultDataMap;
            }
        } else {
            System.out.println(body);
            // todo 暂时不支持NUMBER、DECIMAL、BOOLEAN，后续在考虑
            ExceptionAssert.argumentError("暂时不支持NUMBER、DECIMAL、BOOLEAN");
        }
        // 原始请求参数body
        RequestBodyData originalBody = new RequestBodyData();
        originalBody.setBody(exchange.getRequestDataParam().getParam());
        originalBody.setBodyType(bodyType);
        taskRequestData.setOriginalBody(originalBody);

        // 原始请求参数body
        Map<String, Object> decryptBodyMap = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);
        RequestBodyData originalDecryptBody = new RequestBodyData();
        originalDecryptBody.setBody(decryptBodyMap);
        originalDecryptBody.setBodyType(bodyType);
        taskRequestData.setOriginalDecryptBody(originalDecryptBody);

        // 转化后body
        RequestBodyData targetBody = new RequestBodyData();
        targetBody.setBodyType(bodyType);
        targetBody.setBody(bodyDataMap);
        taskRequestData.setBody(targetBody);

        if (transformTask.getRequestEncryptStatus()) {
            String cryptoType = targetApplicationData.getCryptoType();
            EncryptTypeEnum encryptTypeEnum = EncryptTypeEnum.getEnumByCode(cryptoType);
            ArgumentAssert.notNull(encryptTypeEnum, "未知加密算法");
            String encryptData = "";
            if (Objects.requireNonNull(encryptTypeEnum) == EncryptTypeEnum.SM4) {
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoAlgorithmName(), "加密算法名称不能为空");
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoKey(), "加密key不能为空");
                ArgumentAssert.notEmpty(targetApplicationData.getCryptoIv(), "加密向量不能为空");
                Sm4EncryptAlgorithm sm4EncryptAlgorithm = new Sm4EncryptAlgorithm();
                encryptData = sm4EncryptAlgorithm.encrypt(bodyDataMap,
                        targetApplicationData.getCryptoAlgorithmName(),
                        targetApplicationData.getCryptoKey(),
                        targetApplicationData.getCryptoIv(),
                        targetApplicationData.getPublicKey(),
                        targetApplicationData.getPrivateKey());
            } else if (encryptTypeEnum == EncryptTypeEnum.RSA) {
                ArgumentAssert.notEmpty(targetApplicationData.getPublicKey(), "公钥不能为空");
                ArgumentAssert.notEmpty(targetApplicationData.getPrivateKey(), "私钥不能为空");
                RSAEncryptAlgorithm rsaEncryptAlgorithm = new RSAEncryptAlgorithm();
                encryptData = rsaEncryptAlgorithm.encrypt(bodyDataMap,
                        targetApplicationData.getCryptoAlgorithmName(),
                        targetApplicationData.getCryptoKey(),
                        targetApplicationData.getCryptoIv(),
                        targetApplicationData.getPublicKey(),
                        targetApplicationData.getPrivateKey());
            }
            // 转化后加密body
            RequestBodyData encryptBody = new RequestBodyData();
            encryptBody.setBodyType(bodyType);
            encryptBody.setBody(encryptData);
            taskRequestData.setEncryptBody(encryptBody);
        }
        return taskRequestData;
    }

    /**
     * 转换RequestFieldMapping
     *
     * @param fieldMappingList 字段映射关系表集合
     * @return List<RequestFieldMapping>
     */
    @NotNull
    private static List<RequestFieldMapping> getRequestFieldMappingList(List<FieldMapping> fieldMappingList) {
        List<RequestFieldMapping> requestFieldMappingList = Lists.newArrayList();
        for (FieldMapping fieldMapping : fieldMappingList) {
            RequestFieldMapping requestFieldMapping = new RequestFieldMapping();
            ApiRequestField targetRequestField = fieldMapping.getTargetRequestField();
            ApiRequestField sourceRequestField = fieldMapping.getSourceRequestField();
            requestFieldMapping.setParamCode(targetRequestField.getFieldCode());
            requestFieldMapping.setParamPath(sourceRequestField.getFieldPath());
            requestFieldMapping.setParamType(targetRequestField.getFieldType());
            requestFieldMapping.setRequired(targetRequestField.getRequired());
            requestFieldMapping.setDefaultValue(targetRequestField.getDefaultValue());
            requestFieldMappingList.add(requestFieldMapping);
        }
        return requestFieldMappingList;
    }

    @Override
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ApiResponseField> responseSchemaFields) {
        Object data = taskResponseData.getData();
        ArgumentAssert.notNull(responseSchemaFields, "响应体结构字段集合配置为空");
        List<RequestFieldMapping> requestFieldMappingList = responseFieldToRequestFieldMappingList(responseSchemaFields);
        String jsonBody = JsonUtils.getJson().toJson(data);
        return DataMappingRequestResolver.parseJsonToMap(jsonBody, requestFieldMappingList);
    }


    /**
     * 转换RequestFieldMapping
     *
     * @param fieldMappingList 字段映射关系表集合
     * @return List<RequestFieldMapping>
     */
    @NotNull
    private static List<RequestFieldMapping> responseFieldToRequestFieldMappingList(List<ApiResponseField> fieldMappingList) {
        List<RequestFieldMapping> requestFieldMappingList = Lists.newArrayList();
        for (ApiResponseField fieldMapping : fieldMappingList) {
            RequestFieldMapping requestFieldMapping = new RequestFieldMapping();
            requestFieldMapping.setParamCode(fieldMapping.getFieldCode());
            requestFieldMapping.setParamPath(fieldMapping.getFieldPath());
            requestFieldMapping.setParamType(fieldMapping.getFieldType());
            requestFieldMapping.setRequired(fieldMapping.getRequired());
            requestFieldMapping.setDefaultValue(fieldMapping.getDefaultValue());
            requestFieldMappingList.add(requestFieldMapping);
        }
        return requestFieldMappingList;
    }

    @Override
    public String named() {
        return DataTransformEnum.REQUEST_TRANSFORM.getCode();
    }
}
