package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.Accessors;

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
@Schema(description = "API接口定义更新对象")
public class ApiUpdateDTO implements Serializable {

    private static final long serialVersionUID = -4155867110137958598L;
    @Schema(description = "主键ID", example = "1")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @Schema(description = "所属应用ID", example = "1")
    @NotEmpty(message = "所属应用ID不能为空")
    private String appId;

    @Schema(description = "应用类型")
    private String appType;

    @Schema(description = "所属应用名称")
    private String appName;

    @Schema(description = "API模型编码")
    @NotEmpty(message = "API模型不能为空")
    private String modelCode;

    @Schema(description = "API名称")
    @NotEmpty(message = "API名称不能为空")
    private String apiName;

    @Schema(description = "API路径")
    @NotEmpty(message = "API路径不能为空")
    private String apiPath;

    @Schema(description = "API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    @NotEmpty(message = "API请求类型不能为空")
    private String apiType;

    @Schema(description = "请求数据是否加密（false=明文，true=密文）")
    @NotNull(message = "请求数据加密标记不能为空")
    private Boolean requestIsEncrypted;

    @Schema(description = "响应数据是否加密（false=明文，true=密文）")
    @NotNull(message = "响应数据加密标记不能为空")
    private Boolean responseIsEncrypted;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    @NotEmpty(message = "RPC类型不能为空")
    private String rpcType;

    @Schema(description = "HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @Schema(description = "请求格式：JSON、XML、FORM等")
    @NotEmpty(message = "请求格式不能为空")
    private String requestFormat;

    @Schema(description = "请求结构定义（JSON Schema）")
    @NotEmpty(message = "请求结构定义不能为空")
    private String requestStructureDefinition;

    @Schema(description = "请求数据定义（JSON Schema）")
    @NotEmpty(message = "请求数据定义不能为空")
    private String requestDataDefinition;

    @Schema(description = "响应结构定义（JSON Schema）")
    @NotEmpty(message = "响应数据定义不能为空")
    private String responseStructureDefinition;

    @Schema(description = "认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    @NotNull(message = "认证类型不能为空")
    private Integer authType;

    @Schema(description = "限流值（次/分钟）", example = "1")
    @NotNull(message = "限流值不能为空")
    private Integer rateLimit;

    @Schema(description = "状态：0-禁用，1-启用")
    @NotNull(message = "状态不能为空")
    private Boolean status;

    @Schema(description = "API描述")
    private String description;

    @Schema(description = "请求示例")
    private String requestExample;

    @Schema(description = "响应示例")
    private String responseExample;

}
