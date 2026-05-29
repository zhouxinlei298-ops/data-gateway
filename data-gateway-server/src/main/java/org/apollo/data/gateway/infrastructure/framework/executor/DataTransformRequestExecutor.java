package org.apollo.data.gateway.infrastructure.framework.executor;

import cn.hutool.core.lang.Opt;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.commons.lang3.ObjectUtils;
import org.apollo.data.gateway.domain.repository.mapping.FieldMappingRepository;
import org.apollo.gateway.common.entity.ApiData;
import org.apollo.gateway.common.entity.ApplicationData;
import org.apollo.data.gateway.infrastructure.entity.mapping.FieldMapping;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.constant.GatewayConstant;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.DataTransformEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.TaskBodyRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.DataMappingRequestResolver;
import org.apollo.data.gateway.infrastructure.framework.resolver.RequestBodyDataResolver;
import org.apollo.data.gateway.infrastructure.framework.web.ServerApiDataExchange;
import org.apollo.gateway.common.entity.ResponseFieldData;
import com.github.sparkzxl.core.util.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * description: 请求数据转换执行器
 * <p>
 * 责任：处理源API到目标API的请求数据转换
 * <p>
 * 主要功能：
 * <ul>
 *   <li>字段映射：根据配置的字段映射关系，将源API的请求字段映射到目标API的请求字段</li>
 *   <li>数据转换：支持JSON、OBJECT、JSON_ARRAY等类型的数据转换</li>
 *   <li>Schema应用：根据目标API的Schema定义，构建符合要求的请求结构</li>
 *   <li>加密处理：支持对转换后的数据进行加密</li>
 * </ul>
 * <p>
 * 转换流程：
 * <ol>
 *   <li>构建基础请求数据（目标API信息、URL、请求头等）</li>
 *   <li>加载字段映射配置</li>
 *   <li>获取源API的请求数据</li>
 *   <li>根据字段映射进行数据转换</li>
 *   <li>应用目标API的Schema定义</li>
 *   <li>根据配置决定是否加密</li>
 * </ol>
 *
 * @author zhouxinlei
 * @since 2025-06-12 15:54:53
 */
@Component
public class DataTransformRequestExecutor extends AbstractDataTransformExecutor {

    @Autowired
    private FieldMappingRepository fieldMappingRepository;

    /**
     * 转换请求数据
     * <p>
     * 根据字段映射配置，将源API的请求数据转换为目标API的请求数据
     *
     * @param exchange           请求上下文
     * @param applicationApiData 应用API数据（包含应用和API信息）
     * @param transformTask      数据转换任务配置
     * @return 转换后的任务请求数据
     */
    @Override
    public TaskRequest transformRequest(ServerApiDataExchange exchange, ApplicationAPIData applicationApiData, TransformTask transformTask) {
        // 步骤1: 构建基础请求数据（目标API信息、URL、请求头等）
        TaskRequest taskRequestData = buildBaseTaskRequestData(exchange, transformTask);

        // 步骤2: 获取字段映射配置
        List<FieldMapping> fieldMappingList = getOrLoadFieldMappingList(exchange, transformTask.getRequestMappingId());
        ArgumentAssert.notEmpty(fieldMappingList, "字段映射关系为空，请联系管理员");

        // 步骤3: 获取源API的请求数据
        RequestBodyData requestBodyData = getSourceRequestBody(exchange);

        // 步骤4: 根据字段映射进行数据转换
        SchemaFieldTypeEnum bodyType = requestBodyData.getBodyType();
        Object body = requestBodyData.getBody();
        ApiData targetApiData = taskRequestData.getTargetApiData();
        String requestDataSchemaDefinition = Opt.ofNullable(targetApiData).map(ApiData::getRequestDataDefinition).orElse("");
        Object bodyData = transformRequestBody(body, bodyType, fieldMappingList, requestDataSchemaDefinition);

        // 步骤5: 设置各种格式的请求体
        String encryptedParam = exchange.getRequestDataParam().getParam();
        Map<String, Object> decryptBodyMap = exchange.getAttribute(GatewayConstant.GATEWAY_SOURCE_REQUEST_DATA_DECRYPT_BODY);

        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL, encryptedParam, SchemaFieldTypeEnum.STRING);
        setRequestBody(taskRequestData, TaskBodyRoleEnum.ORIGINAL_DECRYPT, decryptBodyMap,
                RequestBodyDataResolver.inferBodyType(decryptBodyMap, bodyType));
        setRequestBody(taskRequestData, TaskBodyRoleEnum.BODY, bodyData,
                RequestBodyDataResolver.inferBodyType(bodyData, bodyType));

        // 步骤6: 根据配置决定是否加密
        if (Boolean.TRUE.equals(transformTask.getRequestShouldReEncrypt())) {
            ApplicationData targetApplicationData = taskRequestData.getTargetApplicationData();
            String encryptedData = encryptBody(bodyData, targetApplicationData);
            setRequestBody(taskRequestData, TaskBodyRoleEnum.RE_ENCRYPT, encryptedData, SchemaFieldTypeEnum.STRING);
        }
        return taskRequestData;
    }

    /**
     * 转换响应数据
     * <p>
     * 根据响应Schema字段定义，将目标API的响应数据映射为标准格式
     *
     * @param exchange             请求上下文
     * @param taskResponseData     任务响应数据
     * @param responseSchemaFields 响应Schema字段定义
     * @return 映射后的响应数据Map
     */
    @Override
    public Object transformResponse(ServerApiDataExchange exchange, TaskResponseData taskResponseData, List<ResponseFieldData> responseSchemaFields) {
        Object data = taskResponseData.getData();
        if (ObjectUtils.isEmpty(data)) {
            return data;
        }
        ArgumentAssert.notNull(responseSchemaFields, "响应体结构字段集合配置为空");

        // 将响应字段定义转换为数据字段映射
        List<DataFieldMapping> dataFieldMappingList = responseFieldToDataFieldMappingList(responseSchemaFields);
        return transformResponseBody(data, dataFieldMappingList);
    }

    /**
     * 返回执行器名称
     *
     * @return "requestTransform" - 请求转换执行器
     */
    @Override
    public String named() {
        return DataTransformEnum.REQUEST_TRANSFORM.getCode();
    }

    private List<FieldMapping> getOrLoadFieldMappingList(ServerApiDataExchange exchange, Long mappingId) {
        Map<String, List<FieldMapping>> cache = getRequestScopedCache(
                exchange,
                GatewayConstant.GATEWAY_FIELD_MAPPING_CACHE);
        String cacheKey = String.valueOf(mappingId);
        return cache.computeIfAbsent(cacheKey, key -> fieldMappingRepository.listByMappingId(mappingId));
    }

    @SuppressWarnings("unchecked")
    private Object transformResponseBody(Object data, List<DataFieldMapping> dataFieldMappingList) {
        if (data instanceof Map<?, ?> map) {
            return DataMappingRequestResolver.parseJsonToMap((Map<String, Object>) map, dataFieldMappingList);
        }
        if (data instanceof JsonNode jsonNode) {
            return DataMappingRequestResolver.parseJsonToMap(jsonNode, dataFieldMappingList);
        }
        JsonNode jsonNode = DataMappingRequestResolver.OBJECT_MAPPER.valueToTree(data);
        return DataMappingRequestResolver.parseJsonToMap(jsonNode, dataFieldMappingList);
    }
}
