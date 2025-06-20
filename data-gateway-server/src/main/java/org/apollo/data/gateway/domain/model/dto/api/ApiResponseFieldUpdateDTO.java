package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API响应字段定义更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "ApiResponseFieldUpdateDTO", description = "API响应字段定义更新对象")
public class ApiResponseFieldUpdateDTO implements Serializable {

    private static final long serialVersionUID = -6457755832034994213L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty("关联API ID")
    private Long apiId;

    @ApiModelProperty(value = "关联响应结构ID", example = "1")
    private Long schemaId;

    @ApiModelProperty(value = "字段编码")
    private String fieldCode;

    @ApiModelProperty(value = "字段路径（JSONPath格式）")
    private String fieldPath;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、FLOAT、DOUBLE、BOOLEAN、ARRAY、OBJECT等")
    private String fieldType;

    @ApiModelProperty(value = "字段描述")
    private String description;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

}
