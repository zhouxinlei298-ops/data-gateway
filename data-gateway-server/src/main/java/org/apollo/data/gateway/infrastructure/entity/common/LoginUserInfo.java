package org.apollo.data.gateway.infrastructure.entity.common;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 服务端登录会话的用户身份与当前租户信息。
 *
 * @author zhouxinlei
 * @since 2022-11-18
 * @see org.apollo.data.gateway.application.service.context.LoginUserContextManager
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

    /**
     * 返回启用状态名称，缺失状态视为禁用。
     *
     * @return 用户状态展示名称
     */
    public String getStatusName() {
        return Boolean.TRUE.equals(this.status) ? "启用" : "禁用";
    }

}
