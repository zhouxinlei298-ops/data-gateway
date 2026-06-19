package org.apollo.data.gateway.infrastructure.entity.common;

import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import java.io.Serializable;

/**
 * description: 登录请求
 *
 * @author zhouxinlei
 */
@Data
public class AuthRequest implements Serializable {

    private static final long serialVersionUID = 6768418649520287833L;
    @NotEmpty(message = "账户不能为空")
    private String username;

    @NotEmpty(message = "密码不能为空")
    private String password;

    @NotEmpty(message = "验证码标识不能为空")
    private String captchaKey;

    @NotEmpty(message = "验证码不能为空")
    private String captchaCode;

}
