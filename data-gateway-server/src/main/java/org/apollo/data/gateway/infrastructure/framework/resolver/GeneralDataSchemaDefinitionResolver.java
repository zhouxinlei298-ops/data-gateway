package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.entity.task.TransformTask;
import org.apollo.data.gateway.infrastructure.framework.entity.*;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.processor.FieldGetValueProcessor;
import org.apollo.data.gateway.infrastructure.framework.resolver.processor.FieldProcessor;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * description:  标准数据Schema定义解析处理器
 * 负责将API请求和响应数据根据Schema定义映射到标准数据结构中
 *
 * @author zhouxinlei
 * @since 2025-06-22 14:56:59
 */
@Slf4j
@Component
public class GeneralDataSchemaDefinitionResolver implements DataSchemaDefinitionResolver {

    /**
     * 字段角色到处理器的映射
     */
    private final Map<String, FieldProcessor> responseProcessorMap = new LinkedHashMap<>();

    /**
     * 字段值获取到处理器的映射
     */
    private final Map<String, FieldGetValueProcessor> fieldGetValueProcessorMap = new LinkedHashMap<>();
    @Autowired
    private EnvironmentVariableRepository environmentVariableRepository;


    /**
     * 初始化处理器映射
     */
    @PostConstruct
    public void init() {
        // 注册响应字段处理器
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_CODE.getCode(), FieldProcessor.STATUS_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode(), FieldProcessor.STATUS_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_CODE.getCode(), FieldProcessor.ERROR_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode(), FieldProcessor.ERROR_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.RESULT_DATA.getCode(), FieldProcessor.RESULT_DATA_PROCESSOR);

        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.ENVIRONMENT_VARIABLE.getCode(), FieldGetValueProcessor.ENVIRONMENT_VARIABLE_PROCESSOR);
        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.TRANSFORM_TASK.getCode(), FieldGetValueProcessor.TRANSFORM_TASK_VALUE_PROCESSOR);
        fieldGetValueProcessorMap.put(RequestSchemaDatasourceEnum.REQUEST_PARAM.getCode(), FieldGetValueProcessor.REQUEST_PARAM_VALUE_PROCESSOR);
    }

    @Override
    public RequestBodyData resolver2RequestData(String requestDataDefinition, Map<String, Object> data) {
        RequestBodyData bodyData = new RequestBodyData();
        if (StringUtils.isBlank(requestDataDefinition)) {
            bodyData.setBodyType(SchemaFieldTypeEnum.JSON);
            bodyData.setBody(data);
        }
        // 解析请求数据定义
        RequestSchemaDefinition schema = parseRequestSchema(requestDataDefinition);

        // 查找并处理REQUEST_DATA角色的字段
        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();

            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(fieldDef.getXRole())) {
                bodyData.setBodyType(fieldDef.getType());
                Object fieldValue = data.get(fieldName);

                // 校验必填字段
                if (fieldDef.isRequired()) {
                    ArgumentAssert.notNull(fieldValue, "请求数据字段【{}】不能为空", fieldName);
                }

                bodyData.setBody(fieldValue);
                break;
            }
        }

        return bodyData;
    }

    @Override
    public Map<String, Object> resolver2RequestStructureData(String requestStructureSchemaDefinition,
                                                             RequestDataParam requestDataParam,
                                                             TaskRequestData targetRequestData) {
        // 解析请求结构Schema
        RequestSchemaDefinition schema = parseRequestSchema(requestStructureSchemaDefinition);
        Map<String, Object> result = new HashMap<>();
        TransformTask transformTask = targetRequestData.getTransformTask();

        // 获取并缓存环境变量
        String targetAppId = transformTask.getTargetAppId();
        List<EnvironmentVariable> environmentVariableList = environmentVariableRepository.list(
                new LambdaQueryWrapper<EnvironmentVariable>().eq(EnvironmentVariable::getAppId, targetAppId));
        Map<String, EnvironmentVariable> environmentVariableMap = environmentVariableList.stream()
                .collect(Collectors.toMap(EnvironmentVariable::getVariableKey, Function.identity(), (k1, k2) -> k2));

        Map<String, Object> requestDataParamMap = JsonUtils.getJson().toMap(requestDataParam);
        // 处理顶层字段
        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();

            // 处理字段值，支持嵌套结构
            Object value = processField(fieldName, fieldDef, requestDataParamMap, environmentVariableMap, targetRequestData);
            if (value != null || fieldDef.isRequired()) {
                result.put(fieldName, value);
            }
        }

        return result;
    }

    /**
     * 处理单个字段，支持递归处理嵌套对象
     *
     * @param fieldName              字段名称
     * @param fieldDef               字段定义
     * @param environmentVariableMap 环境变量Map
     * @param targetRequestData      任务请求数据
     * @return 处理后的字段值
     */
    @SuppressWarnings("unchecked")
    private Object processField(String fieldName, RequestSchemaDefinition fieldDef,
                                Map<String, Object> requestDataParamMap,
                                Map<String, EnvironmentVariable> environmentVariableMap,
                                TaskRequestData targetRequestData) {
        // 处理嵌套对象
        if (SchemaFieldTypeEnum.OBJECT.equals(fieldDef.getType())) {
            return processNestedObject(fieldDef, requestDataParamMap, environmentVariableMap, targetRequestData);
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
            Object value;
            switch (datasourceEnum) {
                case ENVIRONMENT_VARIABLE:
                    value = fieldGetValueProcessor.process(fieldName, environmentVariableMap);
                    break;
                case TRANSFORM_TASK:
                    value = fieldGetValueProcessor.process(fieldName, targetRequestData);
                    break;
                case REQUEST_PARAM:
                    value = fieldGetValueProcessor.process(fieldName, requestDataParamMap);
                    break;
                default:
                    log.error("未知的数据源类型: {} 对于字段: {}", datasource, fieldName);
                    throw new IllegalArgumentException("未知的数据源类型: " + datasource + " 对于字段: " + fieldName);
            }

            log.debug("处理字段 {}，数据源: {}, 值: {}", fieldName, datasource, value);
            return value;
        } catch (Exception e) {
            log.error("处理字段 {} 时发生异常", fieldName, e);
            throw new RuntimeException("处理字段值时发生异常", e);
        }
    }

    /**
     * 处理嵌套对象类型的字段
     *
     * @param fieldDef               字段定义
     * @param environmentVariableMap 环境变量Map
     * @param targetRequestData      任务请求数据
     * @return Object
     */
    private Map<String, Object> processNestedObject(RequestSchemaDefinition fieldDef,
                                                    Map<String, Object> requestDataParamMap,
                                                    Map<String, EnvironmentVariable> environmentVariableMap,
                                                    TaskRequestData targetRequestData) {
        Map<String, Object> nestedObject = new HashMap<>();
        Map<String, RequestSchemaDefinition> properties = fieldDef.getProperties();

        if (properties != null) {
            for (Map.Entry<String, RequestSchemaDefinition> nestedEntry : properties.entrySet()) {
                String nestedFieldName = nestedEntry.getKey();
                RequestSchemaDefinition nestedFieldDef = nestedEntry.getValue();
                // 递归处理嵌套字段
                Object nestedValue = processField(nestedFieldName, nestedFieldDef, requestDataParamMap, environmentVariableMap, targetRequestData);
                if (nestedValue != null || nestedFieldDef.isRequired()) {
                    nestedObject.put(nestedFieldName, nestedValue);
                }
            }
        }

        return nestedObject;
    }

    @Override
    public Map<String, Object> processJsonData(String schemaDefinition, Object data) {
        // 处理JSON数据，将数据映射到指定的Schema结构
        RequestSchemaDefinition schema = parseRequestSchema(schemaDefinition);
        Map<String, Object> result = new HashMap<>();

        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();

            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(fieldDef.getXRole())) {
                result.put(fieldName, data);
            } else {
                // 非数据字段设置为null
                result.put(fieldName, null);
            }
        }

        return result;
    }

    @Override
    public R responseToResult(String schemaDefinition, Map<String, Object> data) {
        // 将响应数据转换为统一的结果对象
        if (StringUtils.isEmpty(schemaDefinition)) {
            return R.success(data);
        }

        ResponseSchemaDefinition schema = parseResponseSchema(schemaDefinition);
        R result = new R<>();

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
        result.setErrorCode(StringUtils.isEmpty(result.getErrorCode())
                ? String.valueOf(result.getCode())
                : result.getErrorCode());

        // 设置错误信息（如果为空）
        result.setErrorMessage(StringUtils.isEmpty(result.getErrorMessage())
                ? result.getMessage()
                : result.getErrorMessage());

        return result;
    }

    @Override
    public String named() {
        return "general";
    }

    /**
     * 解析请求数据定义
     */
    private RequestSchemaDefinition parseRequestSchema(String schemaDefinition) {
        return JsonUtils.getJson().toJavaObject(schemaDefinition, RequestSchemaDefinition.class);
    }

    /**
     * 解析响应Schema
     */
    private ResponseSchemaDefinition parseResponseSchema(String schemaDefinition) {
        return JsonUtils.getJson().toJavaObject(schemaDefinition, ResponseSchemaDefinition.class);
    }
}
