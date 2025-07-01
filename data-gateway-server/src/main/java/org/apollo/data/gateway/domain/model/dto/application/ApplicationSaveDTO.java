package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import java.io.Serializable;

/**
 * <p>
 * 应用信息保存对象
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
@ApiModel(value = "ApplicationSaveDTO", description = "应用信息保存对象")
public class ApplicationSaveDTO implements Serializable {

    private static final long serialVersionUID = 6200515283240356562L;
    @ApiModelProperty(value = "应用ID")
    private String appId;

    @ApiModelProperty(value = "应用类型")
    @NotEmpty(message = "应用类型不能为空")
    private String appType;

    @ApiModelProperty(value = "应用名称")
    private String appName;

    @ApiModelProperty(value = "应用描述")
    private String description;

    @ApiModelProperty(value = "服务端点URL")
    private String endpoint;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

}
