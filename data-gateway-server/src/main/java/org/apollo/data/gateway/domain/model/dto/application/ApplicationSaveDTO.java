package org.apollo.data.gateway.domain.model.dto.application;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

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

    private static final long serialVersionUID = 2684201098443273055L;
    @ApiModelProperty(value = "主键ID", example = "1")
    private Long id;

    @ApiModelProperty(value = "应用ID")
    private String appId;

    @ApiModelProperty(value = "应用编码")
    private String appCode;

    @ApiModelProperty(value = "应用名称")
    private String appName;

    @ApiModelProperty(value = "应用类型：1-内部系统，2-第三方系统，3-合作伙伴")
    private Integer appType;

    @ApiModelProperty(value = "应用描述")
    private String description;

    @ApiModelProperty(value = "服务端点URL")
    private String endpoint;

    @ApiModelProperty(value = "RPC类型：http,dubbo,websocket")
    private String rpcType;

}
