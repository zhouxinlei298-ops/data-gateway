package org.apollo.data.gateway.application.service.oauth;


import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.CaptchaData;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;

/**
 * description: 登录认证 服务类
 *
 * @author zhouxinlei
 * @since 2022-11-18 14:06:06
 */
public interface TokenService {

    /**
     * 创建登录验证码
     *
     * @return CaptchaData
     */
    CaptchaData createCaptcha();

    /**
     * 登录
     *
     * @param authRequest 登录请求
     * @return AccessTokenData
     */
    AccessTokenData login(AuthRequest authRequest);

    /**
     * 获取登录用户信息
     *
     * @param accessToken 用户token
     * @return LoginUserInfo
     */
    LoginUserInfo userinfo(String accessToken);

    /**
     * 退出登录
     *
     * @return boolean
     */
    boolean logout();
}
