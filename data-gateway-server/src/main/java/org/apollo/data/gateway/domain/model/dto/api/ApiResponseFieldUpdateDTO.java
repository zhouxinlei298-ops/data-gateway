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

    private static final long serialVersionUID = 5128722330051114815L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty("关联API ID")
    private Long apiId;

    @ApiModelProperty("关联API模型数据ID")
    private Long modelDataId;

    @ApiModelProperty("字段编码")
    private String fieldCode;

    @ApiModelProperty("字段名称")
    private String fieldName;

    @ApiModelProperty("字段类型：STRING、NUMBER、BOOLEAN、BIG_DECIMAL、LOCAL_DATE、LOCAL_DATE_TIME等")
    private String fieldType;

    @ApiModelProperty("字段路径（JSONPath格式）")
    private String fieldPath;

    @ApiModelProperty("数据格式：date、date-time、email等")
    private String dataFormat;

    @ApiModelProperty(value = "字段描述")
    private String description;

    @ApiModelProperty(value = "是否必填")
    private Boolean required;

    @ApiModelProperty(value = "默认值")
    private String defaultValue;

    @ApiModelProperty("版本号")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    private Boolean status;

}
