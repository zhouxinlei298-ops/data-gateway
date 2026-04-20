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
        // ---- Builder 模式构建 ----
        RequestSchemaDefinition builderSchema = RequestSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .description("请求参数")
                .property("dataInfo", RequestSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.JSON)
                        .description("dataInfo")
                        .required(true)
                        .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                        .build())
                .build();

        String builderJson = JsonUtils.getJson().toJson(builderSchema);
        System.out.println("Builder 模式输出: " + builderJson);

        // ---- 兼容性验证：使用旧 schema 字符串解析 ----
        String schema = "{\"type\":\"OBJECT\",\"properties\":{\"dataInfo\":{\"type\":\"JSON\",\"description\":\"dataInfo\",\"required\":true,\"properties\":null,\"x-role\":\"request_data\"}},\"required\":false,\"description\":\"请求参数\",\"x-role\":null}";
        System.out.println("原始 schema 字符串: " + schema);

        Map<String, Object> body = Maps.newHashMap();
        body.put("dataInfo", "111111");
        System.out.println("原始数据: " + JsonUtils.getJson().toJson(body));
        DataSchemaDefinitionResolver resolverExecutor = new GeneralDataSchemaDefinitionResolver();
        RequestBodyData requestData = resolverExecutor.resolver2RequestData(schema, body);
        System.out.println("解析结果: " + JsonUtils.getJson().toJson(requestData));

        // 验证 Builder 生成的 schema 也能被正确解析
        RequestBodyData builderRequestData = resolverExecutor.resolver2RequestData(builderJson, body);
        System.out.println("Builder schema 解析结果: " + JsonUtils.getJson().toJson(builderRequestData));

        System.out.println(IdUtil.getSnowflakeNextId());
    }
}
