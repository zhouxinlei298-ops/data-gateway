package org.apollo.data.gateway.domain.service.oauth;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import javax.imageio.ImageIO;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.github.sparkzxl.cache.service.CacheService;
import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestContextHelper;
import com.github.sparkzxl.core.support.LoginExpireException;
import com.github.sparkzxl.core.util.ArgumentAssert;
import com.github.sparkzxl.core.util.HttpRequestUtils;
import com.github.sparkzxl.core.util.SecretUtil;
import com.github.sparkzxl.core.util.TimeUtil;
import com.github.sparkzxl.jwt.entity.JwtUserInfo;
import com.github.sparkzxl.jwt.properties.JwtProperties;
import com.github.sparkzxl.jwt.service.JwtTokenService;
import com.google.common.collect.Lists;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apollo.data.gateway.application.service.oauth.TokenService;
import org.apollo.data.gateway.domain.repository.system.UserRepository;
import org.apollo.data.gateway.infrastructure.entity.common.AccessTokenData;
import org.apollo.data.gateway.infrastructure.entity.common.AuthRequest;
import org.apollo.data.gateway.infrastructure.entity.common.CaptchaData;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.apollo.data.gateway.infrastructure.entity.system.User;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * description: 登录认证 服务实现类
 *
 * @author zhouxinlei
 * @since 2022-11-18 14:10:29
 */
@Service
public class TokenServiceImpl implements TokenService {

    private static final String CAPTCHA_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private static final int CAPTCHA_LENGTH = 4;

    private static final int CAPTCHA_WIDTH = 120;

    private static final int CAPTCHA_HEIGHT = 42;

    private static final Duration CAPTCHA_EXPIRE = Duration.ofMinutes(5);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private CacheService cacheService;

    /** {@inheritDoc} */
    @Override
    public CaptchaData createCaptcha() {
        String captchaCode = randomCaptchaCode();
        String captchaKey = UUID.randomUUID().toString().replace("-", "");
        String cacheKey = StrUtil.format(CacheKeyDefinition.LOGIN_CAPTCHA, captchaKey);
        cacheService.set(cacheKey, captchaCode.toLowerCase(Locale.ROOT), CAPTCHA_EXPIRE);
        CaptchaData captchaData = new CaptchaData();
        captchaData.setCaptchaKey(captchaKey);
        captchaData.setImage(renderCaptchaImage(captchaCode));
        return captchaData;
    }

    /** {@inheritDoc} */
    @Override
    public AccessTokenData login(AuthRequest authRequest) {
        verifyCaptcha(authRequest);
        String username = authRequest.getUsername();
        User user = userRepository.getByUsername(username);
        ArgumentAssert.notNull(user, "账户不存在");
        ArgumentAssert.isTrue(Boolean.TRUE.equals(user.getStatus()), "账户已禁用");
        String decryptPassword = SecretUtil.decryptAesStr(user.getPassword());
        ArgumentAssert.isTrue(decryptPassword.equals(authRequest.getPassword()), "密码不正确");
        long seconds = TimeUtil.toSeconds(jwtProperties.getExpire(), jwtProperties.getUnit());
        LoginUserInfo authUserInfo = new LoginUserInfo();
        authUserInfo.setId(user.getId());
        authUserInfo.setUsername(username);
        authUserInfo.setName(user.getName());
        authUserInfo.setStatus(Boolean.TRUE);
        authUserInfo.setTenantId("master");
        AccessTokenData accessTokenData = new AccessTokenData();
        accessTokenData.setAccessToken(createJwtToken(authUserInfo));
        accessTokenData.setExpiresIn((int) seconds);
        accessTokenData.setTokenType(BaseContextConstants.BEARER_TOKEN);
        // 设置accessToken缓存
        settingCacheToken(accessTokenData, authUserInfo);
        return accessTokenData;
    }

    private void verifyCaptcha(AuthRequest authRequest) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.LOGIN_CAPTCHA, authRequest.getCaptchaKey());
        String captchaCode = cacheService.get(cacheKey);
        try {
            ArgumentAssert.notEmpty(captchaCode, "验证码已过期，请刷新后重试");
            String inputCode = StrUtil.trim(authRequest.getCaptchaCode());
            ArgumentAssert.isTrue(Strings.CI.equals(captchaCode, inputCode), "验证码不正确");
        }
        finally {
            cacheService.del(cacheKey);
        }
    }

    private String randomCaptchaCode() {
        StringBuilder builder = new StringBuilder(CAPTCHA_LENGTH);
        for (int i = 0; i < CAPTCHA_LENGTH; i++) {
            builder.append(CAPTCHA_CHARS.charAt(SECURE_RANDOM.nextInt(CAPTCHA_CHARS.length())));
        }
        return builder.toString();
    }

    private String renderCaptchaImage(String captchaCode) {
        BufferedImage image = new BufferedImage(CAPTCHA_WIDTH, CAPTCHA_HEIGHT, BufferedImage.TYPE_INT_RGB);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(244, 247, 252));
            graphics.fillRect(0, 0, CAPTCHA_WIDTH, CAPTCHA_HEIGHT);
            for (int i = 0; i < 12; i++) {
                graphics.setColor(new Color(random.nextInt(120, 210), random.nextInt(120, 210), random.nextInt(120, 210)));
                int x1 = random.nextInt(CAPTCHA_WIDTH);
                int y1 = random.nextInt(CAPTCHA_HEIGHT);
                int x2 = random.nextInt(CAPTCHA_WIDTH);
                int y2 = random.nextInt(CAPTCHA_HEIGHT);
                graphics.drawLine(x1, y1, x2, y2);
            }
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
            for (int i = 0; i < captchaCode.length(); i++) {
                graphics.setColor(new Color(random.nextInt(20, 120), random.nextInt(40, 130), random.nextInt(80, 180)));
                graphics.drawString(String.valueOf(captchaCode.charAt(i)), 18 + i * 24, 30 + random.nextInt(-3, 4));
            }
        }
        finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(outputStream.toByteArray());
        }
        catch (Exception ex) {
            throw new IllegalStateException("生成验证码失败", ex);
        }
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

    /** {@inheritDoc} */
    @Override
    public LoginUserInfo userinfo(String accessToken) {
        String token = Strings.CS.removeStart(accessToken, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        LoginUserInfo loginUserInfo = cacheService.get(generateKey);
        ArgumentAssert.notNull(loginUserInfo, LoginExpireException::new);
        return loginUserInfo;
    }

    /** {@inheritDoc} */
    @Override
    public boolean logout() {
        HttpServletRequest httpServletRequest = RequestContextHelper.currentHttpServletRequest();
        String token = HttpRequestUtils.getHeader(httpServletRequest, BaseContextConstants.JWT_TOKEN_HEADER);
        if (StringUtils.isBlank(token)) {
            token = HttpRequestUtils.getHeader(httpServletRequest, "token");
        }
        String accessToken = Strings.CS.removeStart(token, BaseContextConstants.BEARER_TOKEN);
        String generateKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, accessToken);
        cacheService.del(generateKey);
        return true;
    }

}
