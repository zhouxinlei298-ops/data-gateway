package org.apollo.data.gateway.infrastructure.entity.api;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.enrich.EnrichField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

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
@Schema(description = "API接口定义")
public class Api implements Serializable {

    private static final long serialVersionUID = -7387126876680728900L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "所属应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "应用类型")
    @TableField("app_type")
    private String appType;

    @Schema(description = "所属应用名称")
    @TableField("app_name")
    private String appName;

    @Schema(description = "模型编码")
    @TableField("model_code")
    private String modelCode;

    @Schema(description = "API名称")
    @TableField("api_name")
    private String apiName;

    @Schema(description = "API路径")
    @TableField("api_path")
    private String apiPath;

    @Schema(description = "API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    @TableField("api_type")
    private String apiType;

    @Schema(description = "API角色：SOURCE-入站源接口，TARGET-出站目标接口")
    @TableField("api_role")
    @EnrichField(ref = "apiRoleName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "apiRole")
    private String apiRole;

    @Schema(description = "API角色名称")
    @TableField(exist = false)
    private String apiRoleName;

    @Schema(description = "源请求是否加密（false=明文，true=密文），仅 SOURCE API 生效，用于入站解密")
    @TableField("request_is_encrypted")
    private Boolean requestIsEncrypted;

    @Schema(description = "响应数据类型（0=明文，1=密文）")
    @TableField("response_is_encrypted")
    private Boolean responseIsEncrypted;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    @TableField("rpc_type")
    @EnrichField(ref = "rpcTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "rpcType")
    private String rpcType;

    @Schema(description = "RPC类型名称")
    @TableField(exist = false)
    private String rpcTypeName;

    @Schema(description = "请求方法：GET、POST、PUT、DELETE等")
    @TableField("request_method")
    @EnrichField(ref = "requestMethodName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "requestMethod")
    private String requestMethod;

    @Schema(description = "请求方法名称")
    @TableField(exist = false)
    private String requestMethodName;

    @Schema(description = "请求格式：JSON、XML、FORM等")
    @TableField("request_format")
    @EnrichField(ref = "requestFormatName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "requestFormat")
    private String requestFormat;

    @Schema(description = "请求格式名称")
    @TableField(exist = false)
    private String requestFormatName;

    @Schema(description = "请求结构解析")
    @TableField("request_data_schema")
    private String requestDataSchema;

    @Schema(description = "请求结构模板ID")
    @TableField("request_data_schema_template_id")
    private Long requestDataSchemaTemplateId;

    @Schema(description = "响应模型解析")
    @TableField("response_result_schema")
    private String responseResultSchema;

    @Schema(description = "响应模型模板ID")
    @TableField("response_result_schema_template_id")
    private Long responseResultSchemaTemplateId;

    @Schema(description = "响应结构解析")
    @TableField("response_data_schema")
    private String responseDataSchema;

    @Schema(description = "响应结构模板ID")
    @TableField("response_data_schema_template_id")
    private Long responseDataSchemaTemplateId;

    @Schema(description = "认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    @TableField("auth_type")
    private Integer authType;

    @Schema(description = "限流值（次/分钟）")
    @TableField("rate_limit")
    private Integer rateLimit;

    @Schema(description = "状态：0-禁用，1-启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "API描述")
    @TableField("description")
    private String description;

    @Schema(description = "请求示例")
    @TableField("request_example")
    private String requestExample;

    @Schema(description = "响应示例")
    @TableField("response_example")
    private String responseExample;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
