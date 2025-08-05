package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.*;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * <p>
 * IP访问规则更新对象
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "IpAccessRuleUpdateDTO", description = "IP访问规则更新对象")
public class IpAccessRuleUpdateDTO implements Serializable {

    private static final long serialVersionUID = 8047218352646783349L;
    @ApiModelProperty("主键ID")
    @NotNull(message = "主键ID不能为空")
    private Long id;

    @ApiModelProperty("应用ID")
    @NotEmpty(message = "应用ID不能为空")
    private String appId;

    @ApiModelProperty("应用名称")
    private String appName;

    @ApiModelProperty(value = "协议类型:TCP")
    @NotEmpty(message = "协议类型不能为空")
    private String protocol;

    @ApiModelProperty(value = "IP网段（CIDR格式）")
    @NotEmpty(message = "IP网段（CIDR格式）不能为空")
    private String cidrIp;

    @ApiModelProperty(value = "端口号，可为空表示所有端口", example = "1")
    private Integer port;

    @ApiModelProperty(value = "描述信息")
    private String description;

    @ApiModelProperty(value = "状态：1-启用，0-禁用")
    private Boolean status;

}
