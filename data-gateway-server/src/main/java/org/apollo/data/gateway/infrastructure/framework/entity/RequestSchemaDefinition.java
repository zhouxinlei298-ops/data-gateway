package org.apollo.data.gateway.infrastructure.framework.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * description: 请求Schema定义
 *
 * @author zhouxinlei
 * @since 2025-06-04 16:45:07
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequestSchemaDefinition implements Serializable {

    @Serial
    private static final long serialVersionUID = 7654675994104998491L;
    /**
     * 字段类型
     */
    private SchemaFieldTypeEnum type;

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
     * @see RequestSchemaRoleEnum
     */
    @JsonProperty(value = "x-role")
    private String xRole;

    /**
     * 数据来源
     *
     * @see RequestSchemaDatasourceEnum
     */
    private String datasource;

    private Map<String, RequestSchemaDefinition> properties;

    /**
     * 链式添加子属性，用于构建嵌套结构
     *
     * @param name       属性名
     * @param definition 属性定义
     * @return this
     */
    public RequestSchemaDefinition property(String name, RequestSchemaDefinition definition) {
        if (this.properties == null) {
            this.properties = new LinkedHashMap<>();
        }
        this.properties.put(name, definition);
        return this;
    }

    /**
     * 自定义 Builder 扩展，支持链式 property() 调用
     */
    public static class RequestSchemaDefinitionBuilder {

        /**
         * 链式添加单个子属性
         *
         * @param name       属性名
         * @param definition 属性定义
         * @return builder
         */
        public RequestSchemaDefinitionBuilder property(String name, RequestSchemaDefinition definition) {
            if (this.properties == null || this.properties.isEmpty()) {
                this.properties = new LinkedHashMap<>();
            }
            this.properties.put(name, definition);
            return this;
        }
    }

}
