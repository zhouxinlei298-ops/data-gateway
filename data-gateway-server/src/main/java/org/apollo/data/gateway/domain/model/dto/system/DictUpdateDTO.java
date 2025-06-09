package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据词典更新对象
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
@ApiModel(value = "DictUpdateDTO", description = "数据词典更新对象")
public class DictUpdateDTO implements Serializable {

    private static final long serialVersionUID = 4403418135419820279L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "父级id")
    private String parentId;

    @ApiModelProperty(value = "数据类别")
    private String dataType;

    @ApiModelProperty(value = "数据标签，多个标签，\"|\"分割")
    private String dataTags;

    @ApiModelProperty(value = "数据编码")
    private String dataCode;

    @ApiModelProperty(value = "数据名称")
    private String dataName;

    @ApiModelProperty(value = "数据值")
    private String dataValue;

    @ApiModelProperty(value = "通用标准代码")
    private String universalStandardCode;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "排序", example = "1")
    private Integer sort;

    @ApiModelProperty(value = "状态（0：禁用，1：启用）")
    private Boolean status;

}
