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
 * API接口定义
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_api")
@ApiModel(value = "Api对象", description = "API接口定义")
public class Api implements Serializable {

    private static final long serialVersionUID = 7323781146814087540L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("所属应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("应用类型")
    @TableField("app_type")
    private String appType;

    @ApiModelProperty("所属应用名称")
    @TableField("app_name")
    private String appName;

    @ApiModelProperty("API模型编码")
    @TableField("model_code")
    private String modelCode;

    @ApiModelProperty("API名称")
    @TableField("api_name")
    private String apiName;

    @ApiModelProperty("API路径")
    @TableField("api_path")
    private String apiPath;

    @ApiModelProperty("API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    @TableField("api_type")
    private String apiType;

    @ApiModelProperty("是否解密：0-否，1-是")
    @TableField("is_decode")
    private Boolean isDecode;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    @TableField("rpc_type")
    private String rpcType;

    @ApiModelProperty("请求方法：GET、POST、PUT、DELETE等")
    @TableField("request_method")
    private String requestMethod;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    @TableField("request_format")
    private String requestFormat;

    @ApiModelProperty("请求结构定义（JSON Schema）")
    @TableField("request_structure_definition")
    private String requestStructureDefinition;

    @ApiModelProperty("请求数据定义（JSON Schema）")
    @TableField("request_data_schema_definition")
    private String requestDataSchemaDefinition;

    @ApiModelProperty("响应数据定义（JSON Schema）")
    @TableField("response_data_schema_definition")
    private String responseDataSchemaDefinition;

    @ApiModelProperty("认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    @TableField("auth_type")
    private Integer authType;

    @ApiModelProperty("限流值（次/分钟）")
    @TableField("rate_limit")
    private Integer rateLimit;

    @ApiModelProperty("状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("API描述")
    @TableField("description")
    private String description;

    @ApiModelProperty("请求示例")
    @TableField("request_example")
    private String requestExample;

    @ApiModelProperty("响应示例")
    @TableField("response_example")
    private String responseExample;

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
