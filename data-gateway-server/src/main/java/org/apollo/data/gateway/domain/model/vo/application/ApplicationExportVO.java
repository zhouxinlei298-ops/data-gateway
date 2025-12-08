package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * <p>
 * 应用信息导出VO对象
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
@ApiModel(value = "ApplicationExportVO", description = "应用信息导出VO对象")
public class ApplicationExportVO implements Serializable {

    private static final long serialVersionUID = 8908443516823692553L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "租户ID")
    private String tenantId;

    @ApiModelProperty(value = "应用ID")
    private String appId;

    @ApiModelProperty(value = "应用类型")
    private String appType;

    @ApiModelProperty(value = "应用名称")
    private String appName;

    @ApiModelProperty("应用类型名称")
    private String appTypeName;

    @ApiModelProperty(value = "应用描述")
    private String description;

    @ApiModelProperty(value = "服务端点URL")
    private String endpoint;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @ApiModelProperty(value = "应用加密配置")
    private ApplicationCryptoExportVO crypto;

    @ApiModelProperty(value = "应用签名配置")
    private ApplicationSignatureExportVO signature;

    @ApiModelProperty(value = "应用环境变量列表")
    private List<EnvironmentVariableExportVO> environmentVariableList;

}
