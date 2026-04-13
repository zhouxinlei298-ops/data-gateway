package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * API模型更新对象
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
@Schema(description = "API模型更新对象")
public class ApiModelUpdateDTO implements Serializable {

    private static final long serialVersionUID = 6075431407582427431L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "模型类型")
    @NotEmpty(message = "模型类型不能为空")
    private String type;

    @Schema(description = "API模型编码")
    @NotEmpty(message = "模型编码不能为空")
    private String code;

    @Schema(description = "模型名称")
    @NotEmpty(message = "模型名称不能为空")
    private String name;

    @Schema(description = "模型描述")
    private String description;

    @Schema(description = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @Schema(description = "状态：1-启用，2-停用，3-已删除")
    @NotNull(message = "状态不能为空")
    private Boolean status;

}
