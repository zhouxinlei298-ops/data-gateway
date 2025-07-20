package org.apollo.gateway.common.entity;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "HeaderData对象", description = "请求头数据")
public class HeaderData implements Serializable {

    private static final long serialVersionUID = -3168838097968410686L;
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("关联API ID")
    private Long apiId;

    @ApiModelProperty("Header键名")
    private String headerKey;

    @ApiModelProperty("Header名称")
    private String headerName;

    @ApiModelProperty("Header固定值（可选）")
    private String headerValue;

    @ApiModelProperty("值类型：1-固定值，2-动态生成，3-用户传入")
    private Integer valueType;

    @ApiModelProperty("值类型名称")
    private String valueTypeName;

    @ApiModelProperty("动态生成表达式")
    private String generatorExpr;

    @ApiModelProperty("是否必填")
    private Boolean required;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("版本号")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    private Boolean status;

}
