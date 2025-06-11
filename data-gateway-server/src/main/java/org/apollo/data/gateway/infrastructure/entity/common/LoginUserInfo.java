package org.apollo.data.gateway.infrastructure.entity.common;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModelProperty;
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
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("租户id")
    private String tenantId;

    @ApiModelProperty("用户名")
    @TableField("username")
    private String username;

    @ApiModelProperty("用户姓名")
    private String name;

    @ApiModelProperty("状态 0禁用,1启用")
    private Boolean status;

    @ApiModelProperty("状态名称")
    private String statusName;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    public String getStatusName() {
        return this.status ? "启用" : "禁用";
    }


}
