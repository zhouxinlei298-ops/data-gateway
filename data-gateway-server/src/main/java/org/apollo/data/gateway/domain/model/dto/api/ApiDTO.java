package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * API接口定义DTO对象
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
@ApiModel(value = "ApiDTO", description = "API接口定义DTO对象")
public class ApiDTO implements Serializable {

    private static final long serialVersionUID = -5891458177807271489L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "所属应用ID", example = "1")
    private String appId;

    @ApiModelProperty(value = "应用类型")
    private String appType;

    @ApiModelProperty(value = "所属应用名称")
    private String appName;

    @ApiModelProperty(value = "API模型编码")
    private String modelCode;

    @ApiModelProperty(value = "API名称")
    private String apiName;

    @ApiModelProperty(value = "API路径")
    private String apiPath;

    @ApiModelProperty("API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    private String apiType;

    @ApiModelProperty("请求数据加密标记（0=明文，1=密文）")
    private Boolean requestIsEncrypted;

    @ApiModelProperty("响应数据加密标记（0=明文，1=密文）")
    private Boolean responseIsEncrypted;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty(value = "HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty(value = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty("请求结构定义（JSON Schema）")
    private String requestStructureDefinition;

    @ApiModelProperty("请求数据定义（JSON Schema）")
    private String requestDataDefinition;

    @ApiModelProperty("响应结构定义（JSON Schema）")
    private String responseStructureDefinition;

    @ApiModelProperty(value = "认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    private Integer authType;

    @ApiModelProperty(value = "限流值（次/分钟）", example = "1")
    private Integer rateLimit;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    private Boolean status;

    @ApiModelProperty(value = "API描述")
    private String description;

    @ApiModelProperty(value = "请求示例")
    private String requestExample;

    @ApiModelProperty(value = "响应示例")
    private String responseExample;

}
