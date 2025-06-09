package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据映射规则更新对象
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
@ApiModel(value = "DataMappingUpdateDTO", description = "数据映射规则更新对象")
public class DataMappingUpdateDTO implements Serializable {

    private static final long serialVersionUID = -2640192749155774312L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "映射名称")
    private String mappingName;

    @ApiModelProperty(value = "映射类型：1-API到API，2-文件到API，3-API到文件")
    private Integer mappingType;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

}
