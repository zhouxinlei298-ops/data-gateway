package org.apollo.data.gateway.infrastructure.framework.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseDataSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.ResponseSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * description: 响应Schema定义
 *
 * @author zhouxinlei
 * @since 2025-06-04 16:45:07
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
     * @see ResponseDataSchemaRoleEnum
     */
    @JsonProperty(value = "x-role")
    private String xRole;

    private Map<String, ResponseSchemaDefinition> properties;

    /**
     * 链式添加子属性，用于构建嵌套结构
     *
     * @param name       属性名
     * @param definition 属性定义
     * @return this
     */
    public ResponseSchemaDefinition property(String name, ResponseSchemaDefinition definition) {
        if (this.properties == null) {
            this.properties = new LinkedHashMap<>();
        }
        this.properties.put(name, definition);
        return this;
    }

    /**
     * 自定义 Builder 扩展，支持链式 property() 调用
     */
    public static class ResponseSchemaDefinitionBuilder {

        /**
         * 链式添加单个子属性
         *
         * @param name       属性名
         * @param definition 属性定义
         * @return builder
         */
        public ResponseSchemaDefinitionBuilder property(String name, ResponseSchemaDefinition definition) {
            if (this.properties == null || this.properties.isEmpty()) {
                this.properties = new LinkedHashMap<>();
            }
            this.properties.put(name, definition);
            return this;
        }
    }

}
