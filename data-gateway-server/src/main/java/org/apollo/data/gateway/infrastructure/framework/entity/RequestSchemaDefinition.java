package org.apollo.data.gateway.infrastructure.framework.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaRoleEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.RequestSchemaDatasourceEnum;
import org.apollo.data.gateway.infrastructure.framework.enums.SchemaFieldTypeEnum;

import java.io.Serializable;
import java.util.Map;

/**
 * description:
 *
 * @author zhouxinlei
 * @since 2025-06-04 16:45:07
 */
@NoArgsConstructor
@Data
public class RequestSchemaDefinition implements Serializable {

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

}
