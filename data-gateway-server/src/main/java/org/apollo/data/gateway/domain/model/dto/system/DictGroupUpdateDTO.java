package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 字典类型分组更新对象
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
@Schema(description = "字典类型分组更新对象")
public class DictGroupUpdateDTO implements Serializable {

    private static final long serialVersionUID = 7164547203167876142L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "类型：(system:系统配置,business:业务配置)")
    private String type;

    @Schema(description = "编码一颗树仅仅有一个统一的编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "描述")
    private String describe;

    @Schema(description = "状态 0禁用,1启用")
    private Boolean status;

}
