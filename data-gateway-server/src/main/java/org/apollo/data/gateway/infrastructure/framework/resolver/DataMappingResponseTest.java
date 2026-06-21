package org.apollo.data.gateway.infrastructure.framework.resolver;

import cn.hutool.core.util.IdUtil;
import com.github.sparkzxl.core.json.JsonUtils;
import org.apollo.data.gateway.infrastructure.framework.entity.ResponseSchemaDefinition;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

/**
 * JSON数据解析工具类，用于根据ApiRequestField定义解析JSON数据
 *
 * @author zhouxinlei
 * @since 2025-06-05 09:17:47
 */
public class DataMappingResponseTest {

    public static void generatorResult() {
        ResponseSchemaDefinition schema = ResponseSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .description("响应信息模型")
                .property("code", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.NUMBER)
                        .description("响应状态码")
                        .xRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode())
                        .required(true)
                        .build())
                .property("message", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("响应消息")
                        .xRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode())
                        .required(true)
                        .build())
                .property("result", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.OBJECT)
                        .description("返回值")
                        .xRole(ResponseSchemaRoleEnum.RESULT_DATA.getCode())
                        .build())
                .property("errorCode", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("错误异常码")
                        .xRole(ResponseSchemaRoleEnum.ERROR_CODE.getCode())
                        .build())
                .property("errorMessage", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("错误信息")
                        .xRole(ResponseSchemaRoleEnum.ERROR_MESSAGE.getCode())
                        .build())
                .build();
        System.out.println(JsonUtils.getJson().toJson(schema));
    }

    public static void generatorDataResult() {
        ResponseSchemaDefinition schema = ResponseSchemaDefinition.builder()
                .type(SchemaFieldTypeEnum.OBJECT)
                .description("响应信息模型")
                .property("status", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.NUMBER)
                        .description("响应状态码")
                        .xRole(ResponseSchemaRoleEnum.STATUS_CODE.getCode())
                        .required(true)
                        .build())
                .property("message", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.STRING)
                        .description("响应消息")
                        .xRole(ResponseSchemaRoleEnum.STATUS_MESSAGE.getCode())
                        .required(true)
                        .build())
                .property("data", ResponseSchemaDefinition.builder()
                        .type(SchemaFieldTypeEnum.OBJECT)
                        .description("返回值")
                        .xRole(ResponseSchemaRoleEnum.RESULT_DATA.getCode())
                        .build())
                .build();
        System.out.println(JsonUtils.getJson().toJson(schema));
    }

    public static void main(String[] args) {
        generatorResult();
        generatorDataResult();
        System.out.println(IdUtil.getSnowflakeNextId());
    }
}
