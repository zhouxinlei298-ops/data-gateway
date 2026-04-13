package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.util.IdUtil;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import com.github.sparkzxl.core.json.JsonUtils;

import java.util.*;

/**
 * JSON数据解析工具类，用于根据ApiRequestField定义解析JSON数据
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
public class DataMappingResponseTest {

    public static String generatorResult() {
        ResponseSchemaDefinition respResponseSchemaDefinition = new ResponseSchemaDefinition();
        respResponseSchemaDefinition.setType(SchemaFieldTypeEnum.OBJECT);
        respResponseSchemaDefinition.setDescription("响应信息模型");

        Map<String, ResponseSchemaDefinition> respProperties = new LinkedHashMap<>();
        ResponseSchemaDefinition codeDefinition = new ResponseSchemaDefinition();
        codeDefinition.setType(SchemaFieldTypeEnum.NUMBER);
        codeDefinition.setDescription("响应状态码");
        codeDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode());
        codeDefinition.setRequired(true);
        respProperties.put("code", codeDefinition);

        ResponseSchemaDefinition messageDefinition = new ResponseSchemaDefinition();
        messageDefinition.setType(SchemaFieldTypeEnum.STRING);
        messageDefinition.setDescription("响应消息");
        messageDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode());
        messageDefinition.setRequired(true);
        respProperties.put("message", messageDefinition);

        ResponseSchemaDefinition resultDefinition = new ResponseSchemaDefinition();
        resultDefinition.setType(SchemaFieldTypeEnum.OBJECT);
        resultDefinition.setDescription("返回值");
        resultDefinition.setXRole(ResponseSchemaRoleEnum.RESULT_DATA.getCode());
        respProperties.put("result", resultDefinition);

        ResponseSchemaDefinition errorCodeDefinition = new ResponseSchemaDefinition();
        errorCodeDefinition.setType(SchemaFieldTypeEnum.STRING);
        errorCodeDefinition.setDescription("错误异常码");
        errorCodeDefinition.setXRole(ResponseSchemaRoleEnum.ERROR_CODE.getCode());
        respProperties.put("errorCode", errorCodeDefinition);

        ResponseSchemaDefinition errorMessageDefinition = new ResponseSchemaDefinition();
        errorMessageDefinition.setType(SchemaFieldTypeEnum.STRING);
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
        respResponseSchemaDefinition.setType(SchemaFieldTypeEnum.OBJECT);
        respResponseSchemaDefinition.setDescription("响应信息模型");

        Map<String, ResponseSchemaDefinition> respProperties = new LinkedHashMap<>();
        ResponseSchemaDefinition codeDefinition = new ResponseSchemaDefinition();
        codeDefinition.setType(SchemaFieldTypeEnum.NUMBER);
        codeDefinition.setDescription("响应状态码");
        codeDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode());
        codeDefinition.setRequired(true);
        respProperties.put("status", codeDefinition);

        ResponseSchemaDefinition messageDefinition = new ResponseSchemaDefinition();
        messageDefinition.setType(SchemaFieldTypeEnum.STRING);
        messageDefinition.setDescription("响应消息");
        messageDefinition.setXRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode());
        messageDefinition.setRequired(true);
        respProperties.put("message", messageDefinition);

        ResponseSchemaDefinition resultDefinition = new ResponseSchemaDefinition();
        resultDefinition.setType(SchemaFieldTypeEnum.OBJECT);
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
