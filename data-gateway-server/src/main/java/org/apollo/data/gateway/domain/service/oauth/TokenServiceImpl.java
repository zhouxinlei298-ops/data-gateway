package org.apollo.data.gateway.domain.service.oauth;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.oauth.TokenService;
import org.apollo.data.gateway.domain.constant.CacheConstant;
import org.apollo.data.gateway.domain.constant.CacheKeyDefinition;
import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.infrastructure.entity.system.User;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.constant.BaseContextConstants;
import org.phoenix.core.support.ArgumentAssert;
import org.phoenix.core.support.LoginExpireException;
import org.phoenix.core.util.HuSecretUtil;
import org.phoenix.core.util.KeyGeneratorUtil;
import org.phoenix.core.util.RequestContextHolderUtils;
import org.phoenix.core.util.TimeUtil;
import org.phoenix.entity.core.JwtUserInfo;
import org.phoenix.jwt.properties.JwtProperties;
import org.phoenix.jwt.service.JwtTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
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
    private GeneralCacheService cacheService;

    @Override
    public AccessTokenData login(AuthRequest authRequest) {
        String username = authRequest.getUsername();
        User user = userRepository.getByUsername(username);
        ArgumentAssert.notNull(user, "账户不存在");
        String decryptPassword = HuSecretUtil.decryptAesStr(user.getPassword());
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
        String token = StringUtils.removeStartIgnoreCase(accessToken, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        LoginUserInfo loginUserInfo = cacheService.get(generateKey);
        ArgumentAssert.notNull(loginUserInfo, LoginExpireException::new);
        return loginUserInfo;
    }

    @Override
    public boolean logout() {
        HttpServletRequest httpServletRequest = RequestContextHolderUtils.getRequest();
        String token = RequestContextHolderUtils.getHeader(httpServletRequest, "token");
        String accessToken = StringUtils.removeStartIgnoreCase(token, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, accessToken);
        cacheService.del(generateKey);
        return true;
    }

}
