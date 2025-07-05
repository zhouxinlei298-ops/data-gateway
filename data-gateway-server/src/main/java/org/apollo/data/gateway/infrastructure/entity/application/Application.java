package org.apollo.data.gateway.infrastructure.entity.application;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.data.gateway.domain.constant.EchoConstant;
import org.phoenix.annotation.echo.EchoField;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 应用信息
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("sys_application")
@ApiModel(value = "Application对象", description = "应用信息")
public class Application implements Serializable {

    private static final long serialVersionUID = -5791871392627307860L;
    @ApiModelProperty("主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @ApiModelProperty("应用ID")
    @TableField("app_id")
    private String appId;

    @ApiModelProperty("应用类型")
    @TableField("app_type")
    @EchoField(target = "appTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String appType;

    @ApiModelProperty("应用类型名称")
    @TableField(exist = false)
    private String appTypeName;

    @ApiModelProperty("应用名称")
    @TableField("app_name")
    private String appName;

    @ApiModelProperty("应用描述")
    @TableField("description")
    private String description;

    @ApiModelProperty("服务端点URL")
    @TableField("endpoint")
    private String endpoint;

    @ApiModelProperty("RPC类型：http,dubbo,websocket")
    @TableField("rpc_type")
    @EchoField(target = "rpcTypeName", api = EchoConstant.DICT_BEAN_NAME, dictType = "rpcType")
    private String rpcType;

    @ApiModelProperty("RPC类型名称")
    @TableField(exist = false)
    private String rpcTypeName;

    @ApiModelProperty("状态 0禁用,1启用")
    @TableField("status")
    private Boolean status;

    @ApiModelProperty("删除状态（0：未删除，1：删除）")
    @TableField("is_delete")
    @TableLogic
    private Boolean isDelete;

    @ApiModelProperty("创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @ApiModelProperty("创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @ApiModelProperty("更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
