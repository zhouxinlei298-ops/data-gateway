package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * API请求体结构定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api_request_schema")
@ApiModel(value = "ApiRequestSchema对象", description = "API请求体结构定义")
public class ApiRequestSchema implements Serializable {

    private static final long serialVersionUID = -2383242308436089899L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("关联API ID")
    @TableField("api_id")
    private Long apiId;

    @ApiModelProperty("版本号")
    @TableField("version")
    private String version;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    @TableField("request_format")
    private String requestFormat;

    @ApiModelProperty("HTTP状态码")
    @TableField("status_code")
    private Integer statusCode;

    @ApiModelProperty("结构类型：1-成功响应，2-错误响应，3-分页响应")
    @TableField("schema_type")
    private Integer schemaType;

    @ApiModelProperty("结构定义（JSON Schema）")
    @TableField("schema_definition")
    private String schemaDefinition;

    @ApiModelProperty("响应示例")
    @TableField("example")
    private String example;

    @ApiModelProperty("是否默认版本")
    @TableField("is_default")
    private Boolean isDefault;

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
