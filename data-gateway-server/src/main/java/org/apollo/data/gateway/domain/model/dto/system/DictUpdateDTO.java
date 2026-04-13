package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;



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
@Schema(description = "数据词典更新对象")
public class DictUpdateDTO implements Serializable {

    private static final long serialVersionUID = 4403418135419820279L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "父级id")
    private String parentId;

    @Schema(description = "数据类别")
    private String dataType;

             @Schema(description = "数据标签，多个标签，\"|\"分割")
    private String dataTags;

    @Schema(description = "数据编码")
    private String dataCode;

    @Schema(description = "数据名称")
    private String dataName;

    @Schema(description = "数据值")
    private String dataValue;

    @Schema(description = "通用标准代码")
    private String universalStandardCode;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "排序", example = "1")
    private Integer sort;

    @Schema(description = "状态（0：禁用，1：启用）")
    private Boolean status;

}
