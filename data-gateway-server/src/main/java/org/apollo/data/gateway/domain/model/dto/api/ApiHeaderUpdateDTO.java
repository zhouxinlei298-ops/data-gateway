package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * API请求头定义更新对象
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
@Schema(description = "API请求头定义更新对象")
public class ApiHeaderUpdateDTO implements Serializable {

    private static final long serialVersionUID = -6678540404216585039L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "关联API ID", example = "1")
    @NotNull(message = "关联API ID不能为空")
    private Long apiId;

    @Schema(description = "Header键名")
    @NotEmpty(message = "Header键名不能为空")
    private String headerKey;

    @Schema(description = "Header名称")
    @NotEmpty(message = "Header名称不能为空")
    private String headerName;

    @Schema(description = "Header固定值（可选）")
    private String headerValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    @NotNull(message = "Header值类型不能为空")
    private Integer valueType;

    @Schema(description = "动态生成表达式")
    private String generatorExpr;

    @Schema(description = "是否必填")
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "版本号")
    @NotEmpty(message = "版本号不能为空")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态必填不能为空")
    private Boolean status;

}
