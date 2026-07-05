package org.apollo.data.gateway.domain.model.dto.mapping;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 值映射项批量保存对象
 *
 * @author zhouxinlei
 * @since 2026-07-05
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@Schema(description = "值映射项批量保存对象")
public class ValueMappingItemBatchSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "所属值映射规则ID")
    @NotNull(message = "值映射规则ID不能为空")
    private Long valueMappingId;

    @Schema(description = "值映射项列表")
    @NotEmpty(message = "值映射项列表不能为空")
    @Valid
    private List<ValueMappingItemSaveDTO> itemList;
}
