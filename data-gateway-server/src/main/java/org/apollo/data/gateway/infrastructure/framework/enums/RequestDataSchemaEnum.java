package org.apollo.data.gateway.infrastructure.framework.enums;

import com.github.sparkzxl.core.json.JsonUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apollo.data.gateway.infrastructure.framework.entity.RequestSchemaDefinition;

/**
 * <p>
 *
 * </p>
 *
 * @author zhouxinlei
 * @version 1.0
 * @since 2026-07-04 08:59
 */
@AllArgsConstructor
@Getter
public enum RequestDataSchemaEnum {

    DATA_INFO("request_schema_dataInfo", RequestSchemaDefinition.builder()
            .type(SchemaFieldTypeEnum.OBJECT)
            .description("请求dataInfo结构")
            .property("dataInfo", RequestSchemaDefinition.builder()
                    .type(SchemaFieldTypeEnum.JSON)
                    .description("dataInfo")
                    .required(true)
                    .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                    .build())
            .build()),

    DATA_LIST("request_schema_dataList", RequestSchemaDefinition.builder()
            .type(SchemaFieldTypeEnum.OBJECT)
            .description("请求dataList结构")
            .property("dataList", RequestSchemaDefinition.builder()
                    .type(SchemaFieldTypeEnum.JSON_ARRAY)
                    .description("dataList")
                    .required(true)
                    .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
                    .build())
            .build()),
    JSON("request_schema_json", RequestSchemaDefinition.builder()
            .type(SchemaFieldTypeEnum.JSON)
            .description("JSON对象请求参数")
            .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
            .build()),

    JSON_ARRAY("request_schema_json_array", RequestSchemaDefinition.builder()
            .type(SchemaFieldTypeEnum.JSON_ARRAY)
            .description("JSON对象集合请求参数")
            .xRole(RequestSchemaRoleEnum.REQUEST_DATA.getCode())
            .build()),

    ;

    private final String code;
    private final RequestSchemaDefinition requestDataSchema;


    public static void main(String[] args) {
        RequestDataSchemaEnum[] dataSchemaEnums = RequestDataSchemaEnum.values();
        for (RequestDataSchemaEnum dataSchemaEnum : dataSchemaEnums) {
            String collectionBuilderJson = JsonUtils.getJson().toJson(dataSchemaEnum.getRequestDataSchema());
            System.out.println(dataSchemaEnum.getCode() + "模式输出:" + collectionBuilderJson);
        }
    }
}
