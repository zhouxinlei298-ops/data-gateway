package org.apollo.gateway.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 响应字段数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@Schema(description = "响应字段数据")
public class ResponseFieldData implements Serializable {

    private static final long serialVersionUID = 3221509398634472485L;
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "关联API ID")
    private Long apiId;

    @Schema(description = "关联API模型数据ID")
    private Long modelDataId;

    @Schema(description = "字段编码")
    private String fieldCode;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @Schema(description = "字段类型名称")
    private String fieldTypeName;

    @Schema(description = "字段路径（JSONPath格式）")
    private String fieldPath;

    @Schema(description = "数据格式：date、date-time、email等")
    private String dataFormat;

    @Schema(description = "数据格式名称")
    private String dataFormatName;

    @Schema(description = "字段描述")
    private String description;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
