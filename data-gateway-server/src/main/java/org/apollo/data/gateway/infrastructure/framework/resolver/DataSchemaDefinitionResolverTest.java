package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.util.IdUtil;
import com.google.common.collect.Maps;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import com.github.sparkzxl.core.json.JsonUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * description: 数据Schema定义解析处理器测试类
 *
 * @author zhouxinlei
 * @since 2025-06-13 14:58:50
 */
public class DataSchemaDefinitionResolverTest {

    public static void main(String[] args) {
        RequestSchemaDefinition requestSchemaDefinition = new RequestSchemaDefinition();
        requestSchemaDefinition.setType(SchemaFieldTypeEnum.OBJECT);
        requestSchemaDefinition.setDescription("请求参数");
        Map<String, RequestSchemaDefinition> properties = new HashMap<>();
        RequestSchemaDefinition paramDefinition = new RequestSchemaDefinition();
        paramDefinition.setType(SchemaFieldTypeEnum.STRING);
        paramDefinition.setRequired(true);
        paramDefinition.setDescription("param");
        paramDefinition.setXRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode());
        properties.put("param", paramDefinition);
        requestSchemaDefinition.setProperties(properties);
        System.out.println(JsonUtils.getJson().toJson(requestSchemaDefinition));
        System.out.println(IdUtil.getSnowflakeNextId());
        String schema = "{\"type\":\"OBJECT\",\"properties\":{\"dataInfo\":{\"type\":\"JSON\",\"description\":\"dataInfo\",\"required\":true,\"properties\":null,\"x-role\":\"request_data\"}},\"required\":false,\"description\":\"请求参数\",\"x-role\":null}";
        System.out.println(schema);
        Map<String, Object> body = Maps.newHashMap();
        body.put("dataInfo", "111111");
        DataSchemaDefinitionResolver resolverExecutor = new GeneralDataSchemaDefinitionResolver();
        RequestBodyData requestData = resolverExecutor.resolver2RequestData(schema, body);
        System.out.println(JsonUtils.getJson().toJson(requestData));
    }
}
