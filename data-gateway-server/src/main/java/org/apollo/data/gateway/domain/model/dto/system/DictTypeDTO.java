package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;


import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 数据词典类型集合DTO对象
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
@Schema(description = "数据词典类型集合DTO对象")
public class DictTypeDTO implements Serializable {

    private static final long serialVersionUID = 588722685296164529L;
    @Schema(description = "数据类别集合")
    @NotNull(message = "数据类别集合不能为空")
    private List<String> dataTypes;
}
