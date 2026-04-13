package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API请求头定义DTO对象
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
@Schema(description = "API请求头定义DTO对象")
public class ApiHeaderDTO implements Serializable {

    private static final long serialVersionUID = 8892613532274599352L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "关联API ID", example = "1")
    private Long apiId;

    @Schema(description = "Header键名")
    private String headerKey;

    @Schema(description = "Header名称")
    private String headerName;

    @Schema(description = "Header固定值（可选）")
    private String headerValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @Schema(description = "动态生成表达式")
    private String generatorExpr;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "版本号")
    private String version;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

}
