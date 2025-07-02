package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.convert.Convert;
import cn.hutool.http.HttpStatus;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.resolver.processor.FieldProcessor;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * description:  标准数据Schema定义解析处理器
 * 负责将API请求和响应数据根据Schema定义映射到标准数据结构中
 *
 * @author zhouxinlei
 * @since 2025-06-22 14:56:59
 */
@Component
public class GeneralDataSchemaDefinitionResolver implements DataSchemaDefinitionResolver {

    /**
     * 字段角色到处理器的映射
     */
    private final Map<String, FieldProcessor> responseProcessorMap = new HashMap<>();

    /**
     * 初始化处理器映射¬
     */
    @PostConstruct
    public void init() {
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_CODE.getCode(), FieldProcessor.STATUS_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode(), FieldProcessor.STATUS_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_CODE.getCode(), FieldProcessor.ERROR_CODE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode(), FieldProcessor.ERROR_MESSAGE_PROCESSOR);
        responseProcessorMap.put(ResponseSchemaRoleEnum.RESULT_DATA.getCode(), FieldProcessor.RESULT_DATA_PROCESSOR);
    }

    @Override
    public RequestBodyData resolver2RequestData(String requestDataSchemaDefinition, Map<String, Object> data) {
        RequestSchemaDefinition schema = parseRequestSchema(requestDataSchemaDefinition);
        RequestBodyData bodyData = new RequestBodyData();

        for (Map.Entry<String, RequestSchemaDefinition> entry : schema.getProperties().entrySet()) {
            String fieldName = entry.getKey();
            RequestSchemaDefinition fieldDef = entry.getValue();
            // 通常只有一个字段被标记为REQUEST_DATA
            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(fieldDef.getXRole())) {
                bodyData.setBodyType(fieldDef.getType());
                Object fieldValue = data.get(fieldName);

                if (fieldDef.isRequired()) {
                    ArgumentAssert.notNull(fieldValue, "请求数据字段[{}]不能为空", fieldName);
                }

                bodyData.setBody(fieldValue);
                break;
            }
        }

        return bodyData;
    }

    @Override
    public Map<String, Object> processJsonData(String schemaDefinition, Object data) {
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
            ArgumentAssert.notNull(roleEnum, "响应结构定义字段类型[{}]不存在", xRole);

            // 获取对应的处理器并执行处理
            FieldProcessor processor = responseProcessorMap.get(xRole);
            if (processor != null) {
                processor.process(result, fieldName, fieldDef, data);
            }
        }

        return result;
    }

    @Override
    public String named() {
        return "general";
    }

    /**
     * 解析请求Schema
     *
     * @param schemaDefinition Schema定义
     * @return RequestSchemaDefinition
     */
    private RequestSchemaDefinition parseRequestSchema(String schemaDefinition) {
        return JsonUtils.getJson().toJavaObject(schemaDefinition, RequestSchemaDefinition.class);
    }

    /**
     * 解析响应Schema
     *
     * @param schemaDefinition Schema定义
     * @return ResponseSchemaDefinition
     */
    private ResponseSchemaDefinition parseResponseSchema(String schemaDefinition) {
        return JsonUtils.getJson().toJavaObject(schemaDefinition, ResponseSchemaDefinition.class);
    }

    /**
     * 处理状态码字段
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    private void processStatusCodeField(R<Object> result, String fieldName,
                                        ResponseSchemaDefinition responseSchemaDefinition,
                                        Map<String, Object> data) {
        Integer statusCode = Convert.toInt(data.get(fieldName), null);

        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notNull(statusCode, "状态码字段不能为空");
        }

        result.setCode(statusCode);
        result.setSuccess(statusCode == HttpStatus.HTTP_OK);
    }

    /**
     * 处理状态消息字段
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    private void processStatusMessageField(R<Object> result, String fieldName,
                                           ResponseSchemaDefinition responseSchemaDefinition,
                                           Map<String, Object> data) {
        String statusMessage = Convert.toStr(data.get(fieldName), null);

        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(statusMessage, "状态消息字段不能为空");
        }

        result.setMessage(statusMessage);
    }

    /**
     * 处理错误码字段
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    private void processErrorCodeField(R<Object> result, String fieldName,
                                       ResponseSchemaDefinition responseSchemaDefinition, Map<String, Object> data) {
        String errorCode = Convert.toStr(data.get(fieldName), null);

        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(errorCode, "错误码字段不能为空");
        }

        result.setErrorCode(errorCode);
    }

    /**
     * 处理错误消息字段
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    private void processErrorMessageField(R<Object> result, String fieldName,
                                          ResponseSchemaDefinition responseSchemaDefinition, Map<String, Object> data) {
        String errorMessage = Convert.toStr(data.get(fieldName), null);

        if (responseSchemaDefinition.isRequired()) {
            ArgumentAssert.notEmpty(errorMessage, "错误信息字段不能为空");
        }

        result.setErrorMessage(errorMessage);
    }

    /**
     * 处理结果数据字段
     *
     * @param result                   响应结果
     * @param fieldName                字段名称
     * @param responseSchemaDefinition 响应Schema定义
     * @param data                     响应结果数据
     */
    private void processResultDataField(R<Object> result, String fieldName,
                                        ResponseSchemaDefinition responseSchemaDefinition, Map<String, Object> data) {
        Object resultData = data.get(fieldName);
        result.setResult(resultData);
    }
}
