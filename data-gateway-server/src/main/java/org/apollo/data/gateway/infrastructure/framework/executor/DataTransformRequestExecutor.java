package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.lang.Opt;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.data.gateway.infrastructure.entity.api.ApiData;
import org.apollo.data.gateway.infrastructure.entity.api.ApiResponseField;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: 请求数据转换执行器
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformRequestExecutor extends AbstractDataTransformExecutor {

    @Autowired
    private FieldMappingRepository fieldMappingRepository;

    @Override
    public TaskRequestData transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        // 构建基础请求数据
        TaskRequestData taskRequestData = buildBaseTaskRequestData(exchange, transformTask);

        // 获取字段映射配置
        List<FieldMapping> fieldMappingList = fieldMappingRepository.listByMappingId(transformTask.getRequestMappingId());
        ArgumentAssert.notEmpty(fieldMappingList, "字段映射关系为空，请联系管理员");

        // 处理请求体数据
        RequestData requestData = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA);
        ArgumentAssert.notNull(requestData, "API请求数据不能为空");
        // 获取请求体和Schema定义
        RequestBodyData requestBodyData = requestData.getBody();
        ArgumentAssert.notNull(requestBodyData, "请求体不能为空");

        SchemaFieldTypeEnum bodyType = requestBodyData.getBodyType();
        Object body = requestBodyData.getBody();
        ApiData targetApiData = taskRequestData.getTargetApiData();
        String schemaDefinition = Opt.ofNullable(targetApiData).map(ApiData::getRequestDataDefinition).orElse("");

        // 根据不同的内容类型处理请求体
        Map<String, Object> bodyDataMap = processRequestBody(body, bodyType, fieldMappingList, schemaDefinition);

        // 设置各种格式的请求体
        String encryptedParam = exchange.getRequestDataParam().getParam();
        Map<String, Object> decryptBodyMap = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);

        setRequestBody(taskRequestData, TaskRequestData::setOriginalBody, encryptedParam, bodyType);
        setRequestBody(taskRequestData, TaskRequestData::setOriginalDecryptBody, decryptBodyMap, bodyType);
        setRequestBody(taskRequestData, TaskRequestData::setBody, bodyDataMap, bodyType);

        // 根据配置进行加密处理
        if (transformTask.getRequestEncryptStatus()) {
            // 从ThreadLocal中获取ApplicationData，避免重复查询
            ApplicationData targetApplicationData = getCurrentApplicationData();
            String encryptedData = encryptBody(bodyDataMap, targetApplicationData);
            setRequestBody(taskRequestData, TaskRequestData::setEncryptBody, encryptedData, bodyType);
        }
        return taskRequestData;
    }

    @Override
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ApiResponseField> responseSchemaFields) {
        Object data = taskResponseData.getData();
        if (ObjectUtils.isEmpty(data)) {
            return data;
        }
        ArgumentAssert.notNull(responseSchemaFields, "响应体结构字段集合配置为空");
        List<DataFieldMapping> dataFieldMappingList = responseFieldToDataFieldMappingList(responseSchemaFields);
        String jsonBody = JsonUtils.getJson().toJson(data);
        return DataMappingRequestResolver.parseJsonToMap(jsonBody, dataFieldMappingList);
    }

    @Override
    public String named() {
        return DataTransformEnum.REQUEST_TRANSFORM.getCode();
    }
}
