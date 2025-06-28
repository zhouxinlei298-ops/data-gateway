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
 * API模型更新对象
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
@ApiModel(value = "ApiModelUpdateDTO", description = "API模型更新对象")
public class ApiModelUpdateDTO implements Serializable {

    private static final long serialVersionUID = 6075431407582427431L;
    @ApiModelProperty(value = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @ApiModelProperty(value = "模型类型")
    @NotEmpty(message = "模型类型不能为空")
    private String type;

    @ApiModelProperty(value = "API模型编码")
    @NotEmpty(message = "模型编码不能为空")
    private String code;

    @ApiModelProperty(value = "模型名称")
    @NotEmpty(message = "模型名称不能为空")
    private String name;

    @ApiModelProperty(value = "模型描述")
    private String description;

    @ApiModelProperty(value = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @ApiModelProperty(value = "状态：1-启用，2-停用，3-已删除")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
