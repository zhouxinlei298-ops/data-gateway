package org.apollo.data.gateway.infrastructure.entity.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * description: 登录验证码数据对象
 *
 * @author zhouxinlei
 */
@Data
@Schema(description = "登录验证码数据对象")
public class CaptchaData implements Serializable {

    private static final long serialVersionUID = -8572969150047077294L;

    @Schema(description = "验证码标识")
    private String captchaKey;

    @Schema(description = "Base64图片")
    private String image;

}
