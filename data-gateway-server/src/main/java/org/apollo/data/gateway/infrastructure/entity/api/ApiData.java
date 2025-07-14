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

    private static final long serialVersionUID = -5342540933744938993L;
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("租户ID")
    private String tenantId;

    @ApiModelProperty("应用ID")
    private String appId;

    @ApiModelProperty("应用类型")
    private String appType;

    @ApiModelProperty("应用名称")
    private String appName;

    @ApiModelProperty("API模型编码")
    private String modelCode;

    @ApiModelProperty("API名称")
    private String apiName;

    @ApiModelProperty("API路径")
    private String apiPath;

    @ApiModelProperty("API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    private String apiType;

    @ApiModelProperty("请求数据加密标记（0=明文，1=加密）")
    private Boolean requestIsEncrypted;

    @ApiModelProperty("响应数据加密标记（0=明文，1=加密）")
    private Boolean responseIsEncrypted;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty("HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty("请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty("请求结构定义（JSON Schema）")
    private String requestStructureDefinition;

    @ApiModelProperty("请求数据定义（JSON Schema）")
    private String requestDataDefinition;

    @ApiModelProperty("响应结构定义（JSON Schema）")
    private String responseStructureDefinition;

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
