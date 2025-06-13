package org.apollo.data.gateway.infrastructure.framework.resolver;

import com.google.common.collect.Maps;
import org.apollo.data.gateway.domain.constant.enums.FieldTypeEnum;
import org.apollo.data.gateway.domain.constant.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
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
            FieldTypeEnum fieldTypeEnum = value.getType();
            if (RequestSchemaRoleEnum.REQUEST_DATA.getCode().equals(xRole)) {
                bodyData.setBodyType(fieldTypeEnum);
                Object o = data.get(key);
                if (value.isRequired()) {
                    ArgumentAssert.notNull(o, "请求数据字段不能为空");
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
    public String named() {
        return "";
    }
}
