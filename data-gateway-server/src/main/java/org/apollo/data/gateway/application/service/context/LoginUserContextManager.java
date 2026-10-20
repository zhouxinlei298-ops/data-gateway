package org.apollo.data.gateway.application.service.context;

import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;

/**
 * 服务端登录身份与当前租户状态管理。
 *
 * @author zhouxinlei
 * @since 2022-11-18
 * @see LoginUserInfo
 */
public interface LoginUserContextManager {

    /**
     * 获取请求用户信息
     *
     * @param token 用户token
     * @return 缓存中的登录用户与当前租户
     */
    LoginUserInfo getUser(String token);

    /**
     * 原子更新存量登录会话的当前租户，不续期且不得重新创建过期会话。
     *
     * @param token 已认证的登录凭据
     * @param tenantId 已校验可用的目标租户
     */
    void changeTenant(String token, String tenantId);

    /**
     * 获取登录用户信息
     *
     * @return 缓存中的登录用户与当前租户
     */
    LoginUserInfo getLoginUser();

}
