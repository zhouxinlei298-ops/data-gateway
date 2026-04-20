package org.apollo.data.gateway.infrastructure.entity.system;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.*;


import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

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
@Schema(description = "IP访问规则")
public class IpAccessRule implements Serializable {

    private static final long serialVersionUID = 8466476449134280918L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "应用名称")
    @TableField("app_name")
    private String appName;

    @Schema(description = "协议类型:TCP")
    @TableField("protocol")
    private String protocol;

    @Schema(description = "IP网段（CIDR格式）")
    @TableField("cidr_ip")
    private String cidrIp;

    @Schema(description = "端口号，可为空表示所有端口")
    @TableField("port")
    private Integer port;

    @Schema(description = "描述信息")
    @TableField("description")
    private String description;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "修改时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @Schema(description = "状态：1-启用，0-禁用")
    @TableField("status")
    private Boolean status;
}
