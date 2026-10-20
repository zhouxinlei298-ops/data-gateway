package org.apollo.data.gateway.domain.service.context;

import java.time.Duration;

import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.util.SecretUtil;
import com.github.sparkzxl.jwt.properties.JwtProperties;
import com.github.sparkzxl.jwt.service.JwtTokenService;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.domain.service.oauth.TokenServiceImpl;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.infrastructure.entity.system.User;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证真实登录流程初始化服务端 master 租户；依赖使用替身，无真实账户与缓存。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see TokenServiceImpl
 */
class TenantLoginInitializationTest {

    /**
     * 每个新 token 的初始租户均由服务端设置为 master，并沿用登录有效期。
     */
    @Test
    void newLoginCachesMasterTenant() {
        CacheService cache = mock(CacheService.class);
        UserRepository users = mock(UserRepository.class);
        JwtTokenService jwt = mock(JwtTokenService.class);
        TokenServiceImpl service = new TokenServiceImpl();
        ReflectionTestUtils.setField(service, "cacheService", cache);
        ReflectionTestUtils.setField(service, "userRepository", users);
        ReflectionTestUtils.setField(service, "jwtTokenService", jwt);
        ReflectionTestUtils.setField(service, "jwtProperties", new JwtProperties());
        when(cache.get("data-gateway:login_captcha:captcha-test")).thenReturn("abcd");
        when(users.getByUsername("test-manager")).thenReturn(new User().setId(7L)
            .setUsername("test-manager")
            .setName("测试用户")
            .setStatus(true)
            .setPassword("test-encrypted-value"));
        when(jwt.createTokenByHmac(any())).thenReturn("new-test-token");
        AuthRequest request = new AuthRequest();
        request.setUsername("test-manager");
        request.setPassword("unit-test-only-input");
        request.setCaptchaKey("captcha-test");
        request.setCaptchaCode("ABCD");
        try (MockedStatic<SecretUtil> secrets = mockStatic(SecretUtil.class)) {
            secrets.when(() -> SecretUtil.decryptAesStr("test-encrypted-value")).thenReturn("unit-test-only-input");
            assertThat(service.login(request).getAccessToken()).isEqualTo("new-test-token");
        }
        ArgumentCaptor<LoginUserInfo> user = ArgumentCaptor.forClass(LoginUserInfo.class);
        verify(cache).set(eq("data-gateway:login_user_token:new-test-token"), user.capture(), eq(Duration.ofHours(2)));
        assertThat(user.getValue().getTenantId()).isEqualTo("master");
        assertThat(user.getValue().getId()).isEqualTo(7L);
        verify(cache).del("data-gateway:login_captcha:captcha-test");
    }

    /**
     * 禁用账户不能创建带启用状态的新登录缓存。
     */
    @Test
    void disabledUserCannotLogin() {
        CacheService cache = mock(CacheService.class);
        UserRepository users = mock(UserRepository.class);
        TokenServiceImpl service = new TokenServiceImpl();
        ReflectionTestUtils.setField(service, "cacheService", cache);
        ReflectionTestUtils.setField(service, "userRepository", users);
        when(cache.get("data-gateway:login_captcha:captcha-test")).thenReturn("abcd");
        when(users.getByUsername("disabled-user")).thenReturn(new User().setId(8L).setStatus(false));
        AuthRequest request = new AuthRequest();
        request.setUsername("disabled-user");
        request.setCaptchaKey("captcha-test");
        request.setCaptchaCode("ABCD");
        assertThatThrownBy(() -> service.login(request)).hasMessageContaining("账户已禁用");
        org.mockito.Mockito.verify(cache, org.mockito.Mockito.never())
            .set(any(String.class), any(), any(Duration.class));
    }

}
