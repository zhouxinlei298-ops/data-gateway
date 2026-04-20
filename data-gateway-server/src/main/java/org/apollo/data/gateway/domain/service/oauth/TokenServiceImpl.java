package org.apollo.data.gateway.domain.service.oauth;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestContextHelper;
import com.github.sparkzxl.core.util.HttpRequestUtils;
import com.github.sparkzxl.core.util.SecretUtil;
import com.github.sparkzxl.jwt.entity.JwtUserInfo;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.application.service.oauth.TokenService;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.infrastructure.entity.system.User;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.support.LoginExpireException;
import com.github.sparkzxl.core.util.TimeUtil;
import com.github.sparkzxl.jwt.properties.JwtProperties;
import com.github.sparkzxl.jwt.service.JwtTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;

import java.time.Duration;
import java.util.Date;

/**
 * description: 登录认证 服务实现类
 *
 * @author zhouxinlei
 * @since 2022-11-18 14:10:29
 */
@Service
public class TokenServiceImpl implements TokenService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JwtProperties jwtProperties;
    @Autowired
    private JwtTokenService jwtTokenService;
    @Autowired
    private CacheService cacheService;

    @Override
    public AccessTokenData login(AuthRequest authRequest) {
        String username = authRequest.getUsername();
        User user = userRepository.getByUsername(username);
        ArgumentAssert.notNull(user, "账户不存在");
        String decryptPassword = SecretUtil.decryptAesStr(user.getPassword());
        ArgumentAssert.isTrue(decryptPassword.equals(authRequest.getPassword()), "密码不正确");
        long seconds = TimeUtil.toSeconds(jwtProperties.getExpire(), jwtProperties.getUnit());
        LoginUserInfo authUserInfo = new LoginUserInfo();
        authUserInfo.setId(user.getId());
        authUserInfo.setUsername(username);
        authUserInfo.setName(user.getName());
        authUserInfo.setStatus(Boolean.TRUE);
        AccessTokenData accessTokenData = new AccessTokenData();
        accessTokenData.setAccessToken(createJwtToken(authUserInfo));
        accessTokenData.setExpiresIn((int) seconds);
        accessTokenData.setTokenType(BaseContextConstants.BEARER_TOKEN);
        //设置accessToken缓存
        settingCacheToken(accessTokenData, authUserInfo);
        return accessTokenData;
    }

    private String createJwtToken(LoginUserInfo authUserInfo) {
        long seconds = TimeUtil.toSeconds(jwtProperties.getExpire(), jwtProperties.getUnit());
        Date expire = DateUtil.offsetSecond(new Date(), (int) seconds);
        JwtUserInfo jwtUserInfo = new JwtUserInfo();
        jwtUserInfo.setId(String.valueOf(authUserInfo.getId()));
        jwtUserInfo.setName(authUserInfo.getName());
        jwtUserInfo.setUsername(authUserInfo.getUsername());
        jwtUserInfo.setSub(authUserInfo.getUsername());
        jwtUserInfo.setIat(System.currentTimeMillis());
        jwtUserInfo.setExpire(expire);
        jwtUserInfo.setAuthorities(Lists.newArrayList("admin"));
        return jwtTokenService.createTokenByHmac(jwtUserInfo);
    }

    private void settingCacheToken(AccessTokenData accessTokenData, LoginUserInfo authUserInfo) {
        cacheService.set(StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, accessTokenData.getAccessToken()),
                authUserInfo, Duration.ofSeconds(accessTokenData.getExpiresIn()));
    }

    @Override
    public LoginUserInfo userinfo(String accessToken) {
        String token = Strings.CS.removeStart(accessToken, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        LoginUserInfo loginUserInfo = cacheService.get(generateKey);
        ArgumentAssert.notNull(loginUserInfo, LoginExpireException::new);
        return loginUserInfo;
    }

    @Override
    public boolean logout() {
        HttpServletRequest httpServletRequest = RequestContextHelper.currentHttpServletRequest();
        String token = HttpRequestUtils.getHeader(httpServletRequest, "token");
        String accessToken = Strings.CS.removeStart(token, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, accessToken);
        cacheService.del(generateKey);
        return true;
    }

}
