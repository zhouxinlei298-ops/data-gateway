package org.apollo.data.gateway.infrastructure.framework.interceptor;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.domain.constant.CacheConstant;
import org.apollo.data.gateway.domain.constant.CacheKeyDefinition;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.phoenix.cache.service.GeneralCacheService;
import org.phoenix.constant.BaseContextConstants;
import org.phoenix.core.context.RequestLocalContextHolder;
import org.phoenix.core.json.JsonUtils;
import org.phoenix.core.spring.SpringContextUtils;
import org.phoenix.core.util.KeyGeneratorUtil;
import org.phoenix.spi.Join;
import org.phoenix.web.interceptor.AbstractInnerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * description: 权限校验拦截器
 *
 * @author zhouxinlei
 * @since 2022-04-13 19:32:54
 */
@Join
@Slf4j
public class PreAuthInterceptor extends AbstractInnerInterceptor {

    @Override
    public void doPreHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String accessToken = request.getHeader(BaseContextConstants.JWT_TOKEN_HEADER);
        String token = StringUtils.remove(accessToken, BaseContextConstants.BEARER_TOKEN);
        RequestLocalContextHolder.setToken(token);
        GeneralCacheService generalCacheService = SpringContextUtils.getBean(GeneralCacheService.class);
        String userTokenKey = StrUtil.format(CacheKeyDefinition.AUTH_USER_TOKEN, token);
        Object val = generalCacheService.get(userTokenKey);
        LoginUserInfo userinfo = JsonUtils.getJson().toJavaObject(val, LoginUserInfo.class);
        if (ObjectUtils.isNotEmpty(userinfo)) {
            RequestLocalContextHolder.setUserId(userinfo.getId());
            RequestLocalContextHolder.setAccount(userinfo.getUsername());
            RequestLocalContextHolder.setName(userinfo.getName());
        }
    }

    @Override
    public void doPostHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView)
            throws Exception {

    }

    @Override
    public int getOrder() {
        return 0;
    }

}
