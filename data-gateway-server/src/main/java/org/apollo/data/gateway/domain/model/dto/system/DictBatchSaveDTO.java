package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 字典项批量保存对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-07-05
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@Schema(description = "字典项批量保存对象")
public class DictBatchSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "字典类别")
    @NotEmpty(message = "字典类别不能为空")
    private String dataType;

    @Schema(description = "字典项列表")
    @NotEmpty(message = "字典项列表不能为空")
    @Valid
    private List<DictSaveDTO> dictList;
}
