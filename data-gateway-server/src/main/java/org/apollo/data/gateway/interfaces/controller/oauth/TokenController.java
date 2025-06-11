package org.apollo.data.gateway.interfaces.controller.oauth;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.oauth.TokenService;
import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.phoenix.annotation.response.Response;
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
@Response
@RestController
@RequestMapping("/oauth")
@Api(tags = {"token管理"})
@RequiredArgsConstructor
public class TokenController {

    private final TokenService tokenService;

    @ApiOperation(value = "用户登录", httpMethod = "POST", response = AccessTokenData.class)
    @PostMapping("/login")
    public AccessTokenData login(@RequestBody AuthRequest authRequest) {
        return tokenService.login(authRequest);
    }

    @ApiOperation(value = "获取登录用户信息", httpMethod = "GET", response = LoginUserInfo.class)
    @GetMapping("/userinfo")
    public LoginUserInfo userinfo(@RequestParam(value = "access_token") String accessToken) {
        return tokenService.userinfo(accessToken);
    }

    @ApiOperation(value = "退出登录", httpMethod = "GET", response = boolean.class)
    @GetMapping("/logout")
    public boolean logout() {
        return tokenService.logout();
    }
}
