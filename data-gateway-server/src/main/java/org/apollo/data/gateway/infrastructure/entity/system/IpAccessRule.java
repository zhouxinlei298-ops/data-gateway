package org.apollo.data.gateway.infrastructure.entity.system;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * IP访问规则
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_ip_access_rule")
@ApiModel(value = "IpAccessRule对象", description = "IP访问规则")
public class IpAccessRule implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("协议类型:TCP")
    @TableField("ip_protocol")
    private String ipProtocol;

    @ApiModelProperty("精确IP地址")
    @TableField("ip_address")
    private String ipAddress;

    @ApiModelProperty("IP网段（CIDR格式）")
    @TableField("cidr_ip")
    private String cidrIp;

    @ApiModelProperty("端口号，可为空表示所有端口")
    @TableField("ip_port")
    private Integer ipPort;

    @ApiModelProperty("描述信息")
    @TableField("description")
    private String description;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("修改时间")
    @TableField("updated_at")
    private LocalDateTime updatedAt;

    @ApiModelProperty("状态：1-启用，0-禁用")
    @TableField("status")
    private Boolean status;
}
