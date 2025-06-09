package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * API请求字段定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_request_field")
@ApiModel(value = "ApiRequestField对象", description = "API请求字段定义")
public class ApiRequestField implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("关联API ID")
    @TableField("api_id")
    private Long apiId;

    @ApiModelProperty("关联响应结构ID")
    @TableField("schema_id")
    private Long schemaId;

    @ApiModelProperty("参数编码")
    @TableField("param_code")
    private String paramCode;

    @ApiModelProperty("参数名称")
    @TableField("param_name")
    private String paramName;

    @ApiModelProperty("参数路径（JSONPath格式）")
    @TableField("param_path")
    private String paramPath;

    @ApiModelProperty("参数位置：1-QUERY，2-PATH，3-BODY，4-FORM")
    @TableField("location")
    private Integer location;

    @ApiModelProperty("参数类型：STRING、NUMBER、BOOLEAN、ARRAY、OBJECT等")
    @TableField("param_type")
    private String paramType;

    @ApiModelProperty("数据格式：date、date-time、email等")
    @TableField("data_format")
    private String dataFormat;

    @ApiModelProperty("是否必填")
    @TableField("required")
    private Boolean required;

    @ApiModelProperty("默认值")
    @TableField("default_value")
    private String defaultValue;

    @ApiModelProperty("最大长度")
    @TableField("max_length")
    private Integer maxLength;

    @ApiModelProperty("最小长度")
    @TableField("min_length")
    private Integer minLength;

    @ApiModelProperty("最大值")
    @TableField("maximum")
    private BigDecimal maximum;

    @ApiModelProperty("最小值")
    @TableField("minimum")
    private BigDecimal minimum;

    @ApiModelProperty("枚举值（JSON数组）")
    @TableField("enum_values")
    private String enumValues;

    @ApiModelProperty("参数描述")
    @TableField("description")
    private String description;

    @ApiModelProperty("示例值")
    @TableField("example")
    private String example;

    @ApiModelProperty("参数版本")
    @TableField("version")
    private String version;

    @ApiModelProperty("状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
