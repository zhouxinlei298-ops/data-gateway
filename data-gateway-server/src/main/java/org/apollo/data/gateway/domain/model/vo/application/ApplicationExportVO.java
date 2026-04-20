package org.apollo.data.gateway.domain.model.vo.application;

import io.swagger.v3.oas.annotations.media.Schema;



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
@Schema(description = "应用信息导出VO对象")
public class ApplicationExportVO implements Serializable {

    private static final long serialVersionUID = 3093462132176076542L;
    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "应用ID")
    private String appId;

    @Schema(description = "应用类型")
    private String appType;

    @Schema(description = "应用名称")
    private String appName;

    @Schema(description = "应用类型名称")
    private String appTypeName;

    @Schema(description = "应用描述")
    private String description;

    @Schema(description = "服务端点URL")
    private String endpoint;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    private String rpcType;

    @Schema(description = "应用加密配置")
    private ApplicationCryptoExportVO crypto;

    @Schema(description = "应用签名配置")
    private ApplicationSignatureExportVO signature;

    @Schema(description = "应用环境变量列表")
    private List<EnvironmentVariableExportVO> environmentVariableList;

}
