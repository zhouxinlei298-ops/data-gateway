package org.apollo.data.gateway.infrastructure.entity.application;

import com.baomidou.mybatisplus.annotation.*;
import com.github.sparkzxl.mybatis.enrich.EnrichField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import org.apollo.gateway.common.constant.EchoConstant;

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
@Schema(description = "应用信息")
public class Application implements Serializable {

    private static final long serialVersionUID = -5791871392627307860L;
    @Schema(description = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "应用ID")
    @TableField("app_id")
    private String appId;

    @Schema(description = "应用类型")
    @TableField("app_type")
    @EnrichField(ref = "appTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "applicationType")
    private String appType;

    @Schema(description = "应用类型名称")
    @TableField(exist = false)
    private String appTypeName;

    @Schema(description = "应用名称")
    @TableField("app_name")
    private String appName;

    @Schema(description = "应用描述")
    @TableField("description")
    private String description;

    @Schema(description = "服务端点URL")
    @TableField("endpoint")
    private String endpoint;

    @Schema(description = "RPC类型：http,dubbo,websocket")
    @TableField("rpc_type")
    @EnrichField(ref = "rpcTypeName", loader = EchoConstant.DICT_BEAN_NAME, dictType = "rpcType")
    private String rpcType;

    @Schema(description = "RPC类型名称")
    @TableField(exist = false)
    private String rpcTypeName;

    @Schema(description = "状态 0禁用,1启用")
    @TableField("status")
    private Boolean status;

    @Schema(description = "删除状态（0：未删除，1：删除）")
    @TableField("is_delete")
    @TableLogic
    private Boolean isDelete;

    @Schema(description = "创建人")
    @TableField(value = "created_by", fill = FieldFill.INSERT)
    private String createdBy;

    @Schema(description = "创建时间")
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @Schema(description = "更新人")
    @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @Schema(description = "更新时间")
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
