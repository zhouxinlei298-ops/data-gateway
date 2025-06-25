package org.apollo.data.gateway.application.service.context;


import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;

/**
 * description: 用户状态管理
 *
 * @author zhouxinlei
 */
public interface LoginUserContextManager {
    /**
     * 获取请求用户信息
     *
     * @param token 用户token
     * @return LoginUserInfo
     */
    LoginUserInfo getUser(String token);

    /**
     * 获取登录用户信息
     *
     * @return LoginUserInfo
     */
    LoginUserInfo getLoginUser();

}
