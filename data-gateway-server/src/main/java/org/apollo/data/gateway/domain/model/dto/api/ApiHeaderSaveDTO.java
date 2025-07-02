package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * API请求头定义保存对象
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
@ApiModel(value = "ApiHeaderSaveDTO", description = "API请求头定义保存对象")
public class ApiHeaderSaveDTO implements Serializable {

    private static final long serialVersionUID = -8802711206949506502L;
    @ApiModelProperty(value = "关联API ID", example = "1")
    @NotNull(message = "关联API ID不能为空")
    private Long apiId;

    @ApiModelProperty("Header键名")
    @NotEmpty(message = "Header键名不能为空")
    private String headerKey;

    @ApiModelProperty(value = "Header名称")
    @NotEmpty(message = "Header名称不能为空")
    private String headerName;

    @ApiModelProperty(value = "Header固定值（可选）")
    private String headerValue;

    @ApiModelProperty(value = "值类型：1-固定值，2-动态生成，3-用户传入")
    @NotNull(message = "Header值类型不能为空")
    private Integer valueType;

    @ApiModelProperty(value = "动态生成表达式")
    private String generatorExpr;

    @ApiModelProperty(value = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    @NotNull(message = "状态必填不能为空")
    private Boolean status;
}
