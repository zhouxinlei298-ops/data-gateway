package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 值映射规则组更新对象
 *
 * @author zhouxinlei
 * @since 2026-05-03
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "值映射规则组更新对象")
public class ValueMappingUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "映射名称")
    private String mappingName;

    @Schema(description = "映射编码")
    private String mappingCode;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态（true启用，false禁用）")
    private Boolean status;

    @Schema(description = "值映射项列表")
    private List<ValueMappingItemDTO> items;
}
