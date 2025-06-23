package org.apollo.data.gateway.infrastructure.framework.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.io.Serializable;
import java.util.Map;

/**
 * description: 响应Schema定义
 *
 * @author zhouxinlei
 * @since 2025-06-04 16:45:07
 */
@NoArgsConstructor
@Data
public class ResponseSchemaDefinition implements Serializable {

    private static final long serialVersionUID = 6585783203715466979L;
    /**
     * 字段类型
     */
    private SchemaFieldTypeEnum type;

    /**
     * 匹配值 错误异常码使用，不匹配，则请求业务失败
     */
    private String matchValue;

    /**
     * 字段描述
     */
    private String description;

    /**
     * 是否必填
     */
    private boolean required;

    /**
     * 字段用途
     *
     * @see ResponseSchemaRoleEnum
     */
    @JsonProperty(value = "x-role")
    private String xRole;

    private Map<String, ResponseSchemaDefinition> properties;

}
