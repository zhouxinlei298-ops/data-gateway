package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * API接口定义更新对象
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
@ApiModel(value = "ApiUpdateDTO", description = "API接口定义更新对象")
public class ApiUpdateDTO implements Serializable {

    private static final long serialVersionUID = -4155867110137958598L;
    @ApiModelProperty(value = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @ApiModelProperty(value = "所属应用ID", example = "1")
    @NotEmpty(message = "所属应用ID不能为空")
    private String appId;

    @ApiModelProperty(value = "应用类型")
    private String appType;

    @ApiModelProperty(value = "所属应用名称")
    private String appName;

    @ApiModelProperty(value = "API模型编码")
    @NotEmpty(message = "API模型不能为空")
    private String modelCode;

    @ApiModelProperty(value = "API名称")
    @NotEmpty(message = "API名称不能为空")
    private String apiName;

    @ApiModelProperty(value = "API路径")
    @NotEmpty(message = "API路径不能为空")
    private String apiPath;

    @ApiModelProperty("API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    @NotEmpty(message = "API请求类型不能为空")
    private String apiType;

    @ApiModelProperty("请求数据加密标记（0=明文，1=加密）")
    @NotNull(message = "请求数据加密标记不能为空")
    private Boolean requestIsEncrypted;

    @ApiModelProperty("响应数据加密标记（0=明文，1=加密）")
    @NotNull(message = "响应数据加密标记不能为空")
    private Boolean responseIsEncrypted;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    @NotEmpty(message = "RPC类型不能为空")
    private String rpcType;

    @ApiModelProperty(value = "HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty(value = "请求格式：JSON、XML、FORM等")
    @NotEmpty(message = "请求格式不能为空")
    private String requestFormat;

    @ApiModelProperty("请求结构定义（JSON Schema）")
    @NotEmpty(message = "请求结构定义不能为空")
    private String requestStructureDefinition;

    @ApiModelProperty("请求数据定义（JSON Schema）")
    @NotEmpty(message = "请求数据定义不能为空")
    private String requestDataDefinition;

    @ApiModelProperty("响应结构定义（JSON Schema）")
    @NotEmpty(message = "响应数据定义不能为空")
    private String responseStructureDefinition;

    @ApiModelProperty(value = "认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    @NotNull(message = "认证类型不能为空")
    private Integer authType;

    @ApiModelProperty(value = "限流值（次/分钟）", example = "1")
    @NotNull(message = "限流值不能为空")
    private Integer rateLimit;

    @ApiModelProperty(value = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @ApiModelProperty(value = "API描述")
    private String description;

    @ApiModelProperty(value = "请求示例")
    private String requestExample;

    @ApiModelProperty(value = "响应示例")
    private String responseExample;

}
