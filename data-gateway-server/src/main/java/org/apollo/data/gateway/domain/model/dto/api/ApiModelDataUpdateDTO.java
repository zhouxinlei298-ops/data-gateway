package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API模型数据更新对象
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
@ApiModel(value = "ApiModelDataUpdateDTO", description = "API模型数据更新对象")
public class ApiModelDataUpdateDTO implements Serializable {

    private static final long serialVersionUID = -8007827018514271204L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "模型编码")
    private String modelId;

    @ApiModelProperty(value = "标签")
    private String tags;

    @ApiModelProperty(value = "字段编码")
    private String fieldCode;

    @ApiModelProperty(value = "字段名称")
    private String fieldName;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

    @ApiModelProperty(value = "版本号")
    private String version;

    @ApiModelProperty(value = "状态：1-启用，2-停用，3-已删除")
    private Boolean status;

}
