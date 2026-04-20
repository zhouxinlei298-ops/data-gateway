package org.apollo.data.gateway.domain.model.dto.system;

import io.swagger.v3.oas.annotations.media.Schema;



import lombok.*;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 系统用户更新对象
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
@Schema(description = "系统用户更新对象")
public class UsersUpdateDTO implements Serializable {

    private static final long serialVersionUID = -3682698711893083371L;
    @Schema(description = "主键ID", example = "1")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "用户姓名")
    private String name;

    @Schema(description = "密码")
    private String password;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "删除状态（0：未删除，1：删除）")
    private Boolean status;

}
