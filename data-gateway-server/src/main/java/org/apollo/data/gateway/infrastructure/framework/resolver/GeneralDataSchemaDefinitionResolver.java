package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.convert.Convert;
import cn.hutool.http.HttpStatus;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * description: 标准数据Schema定义解析处理器
 *
 * @author zhouxinlei
 * @since 2025-06-13 14:57:41
 */
@Component
public class GeneralDataSchemaDefinitionResolver implements DataSchemaDefinitionResolver {

    @Override
    public RequestBodyData resolver2RequestData(String schemaDefinition,
                                                Map<String, Object> data) {
        RequestBodyData bodyData = new RequestBodyData();
        RequestSchemaDefinition requestSchemaDefinition = JsonUtils.getJson().toJavaObject(schemaDefinition, RequestSchemaDefinition.class);
        Map<String, RequestSchemaDefinition> propertiesMap = requestSchemaDefinition.getProperties();
        for (Map.Entry<String, RequestSchemaDefinition> definitionEntry : propertiesMap.entrySet()) {
            String key = definitionEntry.getKey();
            RequestSchemaDefinition value = definitionEntry.getValue();
            String xRole = value.getXRole();
            SchemaFieldTypeEnum schemaFieldTypeEnum = value.getType();
            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(xRole)) {
                bodyData.setBodyType(schemaFieldTypeEnum);
                Object o = data.get(key);
                if (value.isRequired()) {
                    ArgumentAssert.notNull(o, "请求数据字段[{}]不能为空", key);
                }
                bodyData.setBody(o);
            }
        }
        return bodyData;
    }

    @Override
    public Map<String, Object> processJsonData(String schemaDefinition, Object data) {
        Map<String, Object> result = new HashMap<>();
        RequestSchemaDefinition requestSchemaDefinition = JsonUtils.getJson().toJavaObject(schemaDefinition, RequestSchemaDefinition.class);
        Map<String, RequestSchemaDefinition> propertiesMap = requestSchemaDefinition.getProperties();
        for (Map.Entry<String, RequestSchemaDefinition> definitionEntry : propertiesMap.entrySet()) {
            String key = definitionEntry.getKey();
            RequestSchemaDefinition value = definitionEntry.getValue();
            String xRole = value.getXRole();
            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(xRole)) {
                result.put(key, data);
            } else {
                result.put(key, null);
            }
        }
        return result;
    }

    @Override
    public R<Object> responseToResult(String schemaDefinition, Map<String, Object> data) {
        R<Object> r = new R<>();
        ResponseSchemaDefinition responseSchemaDefinition = JsonUtils.getJson().toJavaObject(schemaDefinition, ResponseSchemaDefinition.class);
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

    @Override
    public String named() {
        return "";
    }
}
