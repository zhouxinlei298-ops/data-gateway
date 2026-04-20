package org.apollo.data.gateway.infrastructure.entity.common;

import io.swagger.v3.oas.annotations.media.Schema;

import com.baomidou.mybatisplus.annotation.TableField;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * description: 认证用户实体类
 *
 * @author zhouxinlei
 */
@Data
public class LoginUserInfo implements Serializable {

    private static final long serialVersionUID = 2496415007479199697L;
    @Schema(description = "主键")
    private Long id;

    @Schema(description = "租户id")
    private String tenantId;

    @Schema(description = "用户名")
    @TableField("username")
    private String username;

    @Schema(description = "用户姓名")
    private String name;

    @Schema(description = "状态 0禁用,1启用")
    private Boolean status;

    @Schema(description = "状态名称")
    private String statusName;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return this.status ? "启用" : "禁用";
    }


}
