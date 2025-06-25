package org.apollo.data.gateway.infrastructure.entity.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * API数据信息
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@ApiModel(value = "ApiData对象", description = "API数据信息")
public class ApiData implements Serializable {

    private static final long serialVersionUID = -3062939045607385640L;
    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("应用ID")
    private String appId;

    @ApiModelProperty("应用类型")
    private String appType;

    @ApiModelProperty("应用名称")
    private String appName;

    @ApiModelProperty("模型编码")
    private String modelCode;

    @ApiModelProperty("API名称")
    private String apiName;

    @ApiModelProperty("API路径")
    private String apiPath;

    @ApiModelProperty("是否解密：0-否，1-是")
    private Boolean isDecode;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty("HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty("请求结构定义（JSON Schema）")
    private String requestSchemaDefinition;

    @ApiModelProperty("响应结构定义（JSON Schema）")
    private String responseSchemaDefinition;

    @ApiModelProperty("HTTP状态码")
    private Integer statusCode;

    @ApiModelProperty("认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    private Integer authType;

    @ApiModelProperty("限流值（次/分钟）")
    private Integer rateLimit;

    @ApiModelProperty("API请求头集合")
    private List<ApiHeader> headers;

    @ApiModelProperty("API请求体结构字段集合")
    private List<ApiRequestField> requestFields;

    @ApiModelProperty("API响应体结构字段集合")
    private List<ApiResponseField> responseFields;

}
