package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import com.google.common.collect.Maps;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestBodyData;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.util.List;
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
        RequestBodyData requestData = resolverExecutor.resolveSourceRequestDataSchema(schema, body);
        System.out.println("解析结果: " + JsonUtils.getJson().toJson(requestData));

        // 验证 Builder 生成的 schema 也能被正确解析
        RequestBodyData builderRequestData = resolverExecutor.resolveSourceRequestDataSchema(builderJson, body);
        System.out.println("Builder schema 解析结果: " + JsonUtils.getJson().toJson(builderRequestData));

        // ---- 完全平铺结构：根对象本身就是 REQUEST_DATA，不再包 dataInfo ----
        RequestSchemaDefinition flatBuilderSchema = RequestSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.JSON)
                .description("JSON请求参数")
                .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                .build();
        String flatBuilderJson = JsonUtils.getJson().toJson(flatBuilderSchema);
        Map<String, Object> flatBody = Maps.newHashMap();
        flatBody.put("id", "u-1");
        flatBody.put("name", "张三");
        RequestBodyData flatRequestData = resolverExecutor.resolveSourceRequestDataSchema(flatBuilderJson, flatBody);
        System.out.println("平铺 Builder 模式输出: " + flatBuilderJson);
        System.out.println("平铺原始数据: " + JsonUtils.getJson().toJson(flatBody));
        System.out.println("平铺 schema 解析结果: " + JsonUtils.getJson().toJson(flatRequestData));

        // ---- 集合结构：items 字段本身就是 REQUEST_DATA ----
        RequestSchemaDefinition collectionBuilderSchema = RequestSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .description("订单请求参数")
                .property("items", RequestSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.JSON_ARRAY)
                        .description("订单明细集合")
                        .required(true)
                        .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                        .build())
                .build();
        String collectionBuilderJson = JsonUtils.getJson().toJson(collectionBuilderSchema);
        List<Map<String, Object>> collectionBody = List.of(
                Map.of("skuId", "sku-1", "quantity", 2, "amount", 19.90),
                Map.of("skuId", "sku-2", "quantity", 1, "amount", 9.90)
        );
        RequestBodyData collectionRequestData = resolverExecutor.resolveSourceRequestDataSchema(
                collectionBuilderJson,
                Map.of("items", collectionBody));
        System.out.println("集合 Builder 模式输出: " + collectionBuilderJson);
        System.out.println("集合原始数据: " + JsonUtils.getJson().toJson(collectionBody));
        System.out.println("集合 schema 解析结果: " + JsonUtils.getJson().toJson(collectionRequestData));

        System.out.println(IdUtil.getSnowflakeNextId());
    }
}
