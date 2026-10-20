package org.apollo.data.gateway.domain.service.context;

import cn.hutool.core.util.StrUtil;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.json.JsonUtils;
import com.github.sparkzxl.core.support.LoginExpireException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import lombok.extern.slf4j.Slf4j;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.infrastructure.framework.context.RedisLoginTenantStore;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.stereotype.Service;

/**
 * 通过现有登录缓存解析身份，并委托原子存储更新会话租户。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see LoginUserContextManager
 */
@Slf4j
@Service
public class DefaultLoginUserContextManager implements LoginUserContextManager {

    private final CacheService cacheService;

    private final RedisLoginTenantStore tenantStore;

    /**
     * 创建登录上下文管理器。
     *
     * @param cacheService 既有登录缓存
     * @param tenantStore 保持登录有效期的原子租户更新存储
     */
    public DefaultLoginUserContextManager(CacheService cacheService, RedisLoginTenantStore tenantStore) {
        this.cacheService = cacheService;
        this.tenantStore = tenantStore;
    }

    /** {@inheritDoc} */
    @Override
    public void changeTenant(String token, String tenantId) {
        tenantStore.changeTenant(token, tenantId);
    }

    /** {@inheritDoc} */
    @Override
    public LoginUserInfo getUser(String token) {
        String userTokenKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        Object val = cacheService.get(userTokenKey);
        LoginUserInfo userinfo = JsonUtils.getJson().toJavaObject(val, LoginUserInfo.class);
        ArgumentAssert.notNull(userinfo, LoginExpireException::new);
        return userinfo;
    }

    /** {@inheritDoc} */
    @Override
    public LoginUserInfo getLoginUser() {
        String token = RequestLocalContextHolder.getToken();
        return getUser(token);
    }

}
