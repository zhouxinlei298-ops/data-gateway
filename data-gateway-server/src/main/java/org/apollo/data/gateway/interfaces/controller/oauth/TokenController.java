package org.apollo.data.gateway.interfaces.controller.oauth;


import com.github.sparkzxl.log.annotation.HttpRequestLog;
import com.github.sparkzxl.web.annotation.ResponseResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.oauth.TokenService;
import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.CaptchaData;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 系统用户 前端控制器
 * </p>
 *
 * @author zhouxinlei
 * @since 2022-11-11
 */
@Slf4j
@ResponseResult
@RestController
@RequestMapping("/oauth")
@Tag(name = "token管理")
@RequiredArgsConstructor
public class TokenController {

    private final TokenService tokenService;

    @Operation(summary = "获取登录验证码", method = "GET")
    @HttpRequestLog(value = "获取登录验证码")
    @GetMapping("/captcha")
    public CaptchaData captcha() {
        return tokenService.createCaptcha();
    }

    @Operation(summary = "用户登录", method = "POST")
    @HttpRequestLog(value = "用户登录")
    @PostMapping("/login")
    public AccessTokenData login(@Valid @RequestBody AuthRequest authRequest) {
        return tokenService.login(authRequest);
    }

    @Operation(summary = "获取登录用户信息", method = "GET")
    @HttpRequestLog(value = "获取登录用户信息")
    @GetMapping("/userinfo")
    public LoginUserInfo userinfo(@RequestParam(value = "access_token") String accessToken) {
        return tokenService.userinfo(accessToken);
    }

    @Operation(summary = "退出登录", method = "GET")
    @HttpRequestLog(value = "退出登录")
    @GetMapping("/logout")
    public boolean logout() {
        return tokenService.logout();
    }
}
