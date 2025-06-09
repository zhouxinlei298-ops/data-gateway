package org.apollo.data.gateway.infrastructure.utils;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.IdUtil;
import cn.hutool.http.HttpStatus;
import com.google.common.collect.Maps;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.domain.constant.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.domain.constant.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.domain.model.RequestData;
import org.apollo.data.gateway.domain.model.RequestSchemaDefinition;
import org.apollo.data.gateway.domain.model.ResponseSchemaDefinition;
import org.phoenix.core.base.result.R;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;

import java.util.*;

/**
 * description: 请求体结构工具类
 *
 * @author zhouxinlei
 * @since 2025-06-06 09:32:01
 */
public class RequestSchemaUtils {

    public static RequestData resolver2RequestData(String schema, Map<String, Object> data) {
        RequestData requestData = new RequestData();
        RequestSchemaDefinition requestSchemaDefinition = JsonUtils.getJson().toJavaObject(schema, RequestSchemaDefinition.class);
        Map<String, RequestSchemaDefinition> propertiesMap = requestSchemaDefinition.getProperties();
        for (Map.Entry<String, RequestSchemaDefinition> definitionEntry : propertiesMap.entrySet()) {
            String key = definitionEntry.getKey();
            RequestSchemaDefinition value = definitionEntry.getValue();
            String xRole = value.getXRole();
            FieldTypeEnum fieldTypeEnum = value.getType();
            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(xRole)) {
                requestData.setBodyType(fieldTypeEnum);
                requestData.setEncrypt(value.isEncrypt());
                Object o = data.get(key);
                if (value.isRequired()) {
                    ArgumentAssert.notNull(o, "请求数据字段不能为空");
                }
                if (fieldTypeEnum == FieldTypeEnum.STRING) {
                    requestData.setBody(o);
                }
                if (fieldTypeEnum == FieldTypeEnum.ARRAY) {
                    List<Object> body = Convert.toList(Object.class, o);
                    requestData.setBody(body);
                }
            }
        }
        return requestData;
    }


    public static void main(String[] args) {
        RequestSchemaDefinition requestSchemaDefinition = new RequestSchemaDefinition();
        requestSchemaDefinition.setType(FieldTypeEnum.OBJECT);
        requestSchemaDefinition.setDescription("请求参数");
        Map<String, RequestSchemaDefinition> properties = new HashMap<>();
        RequestSchemaDefinition paramDefinition = new RequestSchemaDefinition();
        paramDefinition.setType(FieldTypeEnum.STRING);
        paramDefinition.setRequired(true);
        paramDefinition.setEncrypt(true);
        paramDefinition.setDescription("param");
        paramDefinition.setXRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode());
        properties.put("param", paramDefinition);
        requestSchemaDefinition.setProperties(properties);
        System.out.println(JsonUtils.getJson().toJson(requestSchemaDefinition));
        System.out.println(IdUtil.getSnowflakeNextId());
        String schema = "{\"type\":\"OBJECT\",\"properties\":{\"dataInfo\":{\"type\":\"STRING\",\"description\":\"dataInfo\",\"required\":true,\"properties\":null,\"x-role\":\"request_data\",\"isEncrypt\":true}},\"required\":false,\"description\":\"请求参数\",\"x-role\":null}";
        System.out.println(schema);
        Map<String, Object> body = Maps.newHashMap();
        body.put("dataInfo", "111111");
        RequestData requestData = RequestSchemaUtils.resolver2RequestData(schema, body);
        System.out.println(JsonUtils.getJson().toJson(requestData));
    }
}
