package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API请求头定义更新对象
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
@ApiModel(value = "ApiHeaderUpdateDTO", description = "API请求头定义更新对象")
public class ApiHeaderUpdateDTO implements Serializable {

    private static final long serialVersionUID = -6678540404216585039L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "关联API ID", example = "1")
    private Long apiId;

    @ApiModelProperty("Header键名")
    private String headerKey;

    @ApiModelProperty(value = "Header名称")
    private String headerName;

    @ApiModelProperty(value = "Header固定值（可选）")
    private String headerValue;

    @ApiModelProperty(value = "值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @ApiModelProperty(value = "动态生成表达式")
    private String generatorExpr;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "版本")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

}
