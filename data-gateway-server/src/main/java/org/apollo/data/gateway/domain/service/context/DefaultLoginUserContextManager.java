package org.apollo.data.gateway.domain.service.context;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.domain.constant.CacheConstant;
import org.apollo.data.gateway.domain.constant.CacheKeyDefinition;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.LoginExpireException;
import org.phoenix.core.util.KeyGeneratorUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * description: 用户状态管理实现
 *
 * @author zhouxinlei
 */
@Slf4j
@Service
public class DefaultLoginUserContextManager implements LoginUserContextManager {

    @Resource
    private GeneralCacheService generalCacheService;

    @Override
    public LoginUserInfo getUser(String token) {
        String userTokenKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        Object val = generalCacheService.get(userTokenKey);
        LoginUserInfo userinfo = JsonUtils.getJson().toJavaObject(val, LoginUserInfo.class);
        ArgumentAssert.notNull(userinfo, LoginExpireException::new);
        return userinfo;
    }

    @Override
    public LoginUserInfo getLoginUser() {
        String token = RequestLocalContextHolder.getToken();
        return getUser(token);
    }
}
