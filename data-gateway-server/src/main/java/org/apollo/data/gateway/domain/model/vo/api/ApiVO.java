package org.apollo.data.gateway.domain.model.vo.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * API接口定义VO对象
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
@ApiModel(value = "ApiVO", description = "API接口定义VO对象")
public class ApiVO implements Serializable {

    private static final long serialVersionUID = -1901296875611179704L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private String tenantId;

    @ApiModelProperty(value = "所属应用ID", example = "1")
    private String appId;

    @ApiModelProperty(value = "应用类型")
    private String appType;

    @ApiModelProperty(value = "所属应用名称")
    private String appName;

    @ApiModelProperty(value = "API模型ID")
    private String modelCode;

    @ApiModelProperty(value = "API名称")
    private String apiName;

    @ApiModelProperty(value = "API路径")
    private String apiPath;

    @ApiModelProperty("API请求类型：CREATE-新增，UPDATE-修改，VIEW-查看，PAGE-分页，LIST-列表，DELETE-删除")
    private String apiType;

    @ApiModelProperty("请求数据加密标记（0=明文，1=密文）")
    private Boolean requestIsEncrypted;

    @ApiModelProperty("请求数据加密标记名称")
    private String requestIsEncryptedName;

    @ApiModelProperty("响应数据加密标记（0=明文，1=密文）")
    private Boolean responseIsEncrypted;

    @ApiModelProperty("响应数据加密标记名称")
    private String responseIsEncryptedName;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty("RPC类型名称")
    private String rpcTypeName;

    @ApiModelProperty(value = "HTTP方法：GET、POST、PUT、DELETE等")
    private String requestMethod;

    @ApiModelProperty("请求方法名称")
    private String requestMethodName;

    @ApiModelProperty(value = "请求格式：JSON、XML、FORM等")
    private String requestFormat;

    @ApiModelProperty("请求格式名称")
    private String requestFormatName;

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

    @ApiModelProperty("状态 0禁用,1启用")
    private String statusName;

    @ApiModelProperty(value = "API描述")
    private String description;

    @ApiModelProperty(value = "请求示例")
    private String requestExample;

    @ApiModelProperty(value = "响应示例")
    private String responseExample;

    @ApiModelProperty(value = "创建人")
    private String createdBy;

    @ApiModelProperty(value = "创建时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新人")
    private String updatedBy;

    @ApiModelProperty(value = "更新时间")
    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    @JsonSerialize(using = LocalDateTimeSerializer.class)
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return status ? "启用" : "禁用";
    }

    public String getRequestIsEncryptedName() {
        return requestIsEncrypted ? "加密" : "明文";
    }

    public String getResponseIsEncryptedName() {
        return responseIsEncrypted ? "加密" : "明文";
    }
}
