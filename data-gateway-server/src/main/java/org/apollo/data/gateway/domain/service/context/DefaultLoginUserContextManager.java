package org.apollo.data.gateway.domain.service.context;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.LoginExpireException;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

/**
 * description: 用户状态管理实现
 *
 * @author zhouxinlei
 */
@Slf4j
@Service
public class DefaultLoginUserContextManager implements LoginUserContextManager {

    @Resource
    private CacheService cacheService;

    @Override
    public LoginUserInfo getUser(String token) {
        String userTokenKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        Object val = cacheService.get(userTokenKey);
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
