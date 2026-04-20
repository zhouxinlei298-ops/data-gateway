package org.apollo.gateway.common.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 请求头数据
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@Schema(description = "请求头数据")
public class HeaderData implements Serializable {

    private static final long serialVersionUID = -3168838097968410686L;
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "关联API ID")
    private Long apiId;

    @Schema(description = "Header键名")
    private String headerKey;

    @Schema(description = "Header名称")
    private String headerName;

    @Schema(description = "Header固定值（可选）")
    private String headerValue;

    @Schema(description = "值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @Schema(description = "值类型名称")
    private String valueTypeName;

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
