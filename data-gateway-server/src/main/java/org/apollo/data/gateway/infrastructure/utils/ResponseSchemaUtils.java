package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.domain.constant.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * description: 响应体结构工具类
 *
 * @author zhouxinlei
 * @since 2025-06-06 09:31:42
 */
public class ResponseSchemaUtils {

    public static R<Object> responseToResult(String schema, Map<String, Object> data) {
        R<Object> r = new R<>();
        ResponseSchemaDefinition responseSchemaDefinition = JsonUtils.getJson().toJavaObject(schema, ResponseSchemaDefinition.class);
        Map<String, ResponseSchemaDefinition> propertiesMap = responseSchemaDefinition.getProperties();
        for (Map.Entry<String, ResponseSchemaDefinition> definitionEntry : propertiesMap.entrySet()) {
            String key = definitionEntry.getKey();
            ResponseSchemaDefinition value = definitionEntry.getValue();
            String xRole = value.getXRole();
            if (ResponseSchemaRoleEnum.STATUS_CODE.getCode().equals(xRole)) {
                Integer statusCode = Convert.toInt(data.get(key), null);
                if (value.isRequired()) {
                    ArgumentAssert.notNull(statusCode, "状态码字段不能为空");
                }
                r.setCode(statusCode);
                r.setSuccess(statusCode == HttpStatus.HTTP_OK);
            }
            if (ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode().equals(xRole)) {
                String statusMessage = Convert.toStr(data.get(key), null);
                if (value.isRequired()) {
                    ArgumentAssert.notEmpty(statusMessage, "状态消息字段不能为空");
                }
                r.setMessage(statusMessage);
            }
            if (ResponseSchemaRoleEnum.ERROR_CODE.getCode().equals(xRole)) {
                String errorCode = Convert.toStr(data.get(key), null);
                if (value.isRequired()) {
                    ArgumentAssert.notEmpty(errorCode, "错误码字段不能为空");
                }
                r.setErrorCode(errorCode);
            }
            if (ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode().equals(xRole)) {
                String errorMessage = Convert.toStr(data.get(key), null);
                if (value.isRequired()) {
                    ArgumentAssert.notEmpty(errorMessage, "错误信息字段不能为空");
                }
                r.setErrorMessage(errorMessage);
            }
            if (ResponseSchemaRoleEnum.RESULT_DATA.getCode().equals(xRole)) {
                Object resultData = data.get(key);
                r.setResult(resultData);
            }
        }
        return r;
    }

    public static String generatorResult() {
        ResponseSchemaDefinition respResponseSchemaDefinition = new ResponseSchemaDefinition();
        respResponseSchemaDefinition.setType(FieldTypeEnum.OBJECT);
        respResponseSchemaDefinition.setDescription("响应信息模型");

        Map<String, ResponseSchemaDefinition> respProperties = new LinkedHashMap<>();
        ResponseSchemaDefinition codeDefinition = new ResponseSchemaDefinition();
        codeDefinition.setType(FieldTypeEnum.NUMBER);
        codeDefinition.setDescription("响应状态码");
        codeDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode());
        codeDefinition.setRequired(true);
        respProperties.put("code", codeDefinition);

        ResponseSchemaDefinition messageDefinition = new ResponseSchemaDefinition();
        messageDefinition.setType(FieldTypeEnum.STRING);
        messageDefinition.setDescription("响应消息");
        messageDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode());
        messageDefinition.setRequired(true);
        respProperties.put("message", messageDefinition);

        ResponseSchemaDefinition resultDefinition = new ResponseSchemaDefinition();
        resultDefinition.setType(FieldTypeEnum.OBJECT);
        resultDefinition.setDescription("返回值");
        resultDefinition.setXRole(ResponseSchemaRoleEnum.RESULT_DATA.getCode());
        respProperties.put("result", resultDefinition);

        ResponseSchemaDefinition errorCodeDefinition = new ResponseSchemaDefinition();
        errorCodeDefinition.setType(FieldTypeEnum.STRING);
        errorCodeDefinition.setDescription("错误异常码");
        errorCodeDefinition.setXRole(ResponseSchemaRoleEnum.ERROR_CODE.getCode());
        respProperties.put("errorCode", errorCodeDefinition);

        ResponseSchemaDefinition errorMessageDefinition = new ResponseSchemaDefinition();
        errorMessageDefinition.setType(FieldTypeEnum.STRING);
        errorMessageDefinition.setDescription("错误信息");
        errorMessageDefinition.setXRole(ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode());
        respProperties.put("errorMessage", errorMessageDefinition);
        respResponseSchemaDefinition.setProperties(respProperties);
        String jsonResult = JsonUtils.getJson().toJson(respResponseSchemaDefinition);
        System.out.println(jsonResult);
        return jsonResult;
    }

    public static String generatorDataResult() {
        ResponseSchemaDefinition respResponseSchemaDefinition = new ResponseSchemaDefinition();
        respResponseSchemaDefinition.setType(FieldTypeEnum.OBJECT);
        respResponseSchemaDefinition.setDescription("响应信息模型");

        Map<String, ResponseSchemaDefinition> respProperties = new LinkedHashMap<>();
        ResponseSchemaDefinition codeDefinition = new ResponseSchemaDefinition();
        codeDefinition.setType(FieldTypeEnum.NUMBER);
        codeDefinition.setDescription("响应状态码");
        codeDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode());
        codeDefinition.setRequired(true);
        respProperties.put("status", codeDefinition);

        ResponseSchemaDefinition messageDefinition = new ResponseSchemaDefinition();
        messageDefinition.setType(FieldTypeEnum.STRING);
        messageDefinition.setDescription("响应消息");
        messageDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode());
        messageDefinition.setRequired(true);
        respProperties.put("message", messageDefinition);

        ResponseSchemaDefinition resultDefinition = new ResponseSchemaDefinition();
        resultDefinition.setType(FieldTypeEnum.OBJECT);
        resultDefinition.setDescription("返回值");
        resultDefinition.setXRole(ResponseSchemaRoleEnum.RESULT_DATA.getCode());
        respProperties.put("data", resultDefinition);

        respResponseSchemaDefinition.setProperties(respProperties);
        String jsonResult = JsonUtils.getJson().toJson(respResponseSchemaDefinition);
        System.out.println(jsonResult);
        return jsonResult;
    }


    public static void main(String[] args) {
        generatorResult();
        generatorDataResult();
        System.out.println(IdUtil.getSnowflakeNextId());
    }
}
