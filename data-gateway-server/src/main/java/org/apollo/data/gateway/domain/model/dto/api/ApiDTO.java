package org.apollo.data.gateway.domain.model.dto.api;

import io.swagger.v3.oas.annotations.media.Schema;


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
@Schema(description = "API接口定义DTO对象")
public class ApiDTO implements Serializable {

    private static final long serialVersionUID = -5891458177807271489L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "所属应用ID", example = "1")
    private String appId;

    @Schema(description = "应用类型")
    private String appType;

    @Schema(description = "所属应用名称")
    private String appName;

    @Schema(description = "模型编码")
    private String modelCode;

    @Schema(description = "API名称")
    private String apiName;

    @Schema(description = "API路径")
    private String apiPath;

    @Schema(description = "API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    private String apiType;

    @Schema(description = "API角色：SOURCE-入站源接口，TARGET-出站目标接口")
    private String apiRole;

    @Schema(description = "源请求是否加密（false=明文，true=密文），仅 SOURCE API 生效，用于入站解密")
    private Boolean requestIsEncrypted;

    @Schema(description = "响应数据类型（0=明文，1=密文）")
    private Boolean responseIsEncrypted;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @Schema(description = "HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @Schema(description = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @Schema(description = "请求结构解析")
    private String requestDataSchema;

    @Schema(description = "请求结构模板编码")
    private String requestDataSchemaTemplateCode;

    @Schema(description = "响应模型解析")
    private String responseResultSchema;

    @Schema(description = "响应模型模板编码")
    private String responseResultSchemaTemplateCode;

    @Schema(description = "响应结构解析")
    private String responseDataSchema;

    @Schema(description = "响应结构模板编码")
    private String responseDataSchemaTemplateCode;

    @Schema(description = "认证类型：0-无认证，1-API Key，2-OAuth2，3-JWT")
    private Integer authType;

    @Schema(description = "限流值（次/分钟）", example = "1")
    private Integer rateLimit;

    @Schema(description = "状态：0-禁用，1-启用")
    private Boolean status;

    @Schema(description = "API描述")
    private String description;

    @Schema(description = "请求示例")
    private String requestExample;

    @Schema(description = "响应示例")
    private String responseExample;

}
