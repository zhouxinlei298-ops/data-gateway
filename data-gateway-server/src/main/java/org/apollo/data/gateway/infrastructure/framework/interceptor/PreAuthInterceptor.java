package org.apollo.data.gateway.infrastructure.framework.interceptor;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.spring.SpringContextUtils;
import com.github.sparkzxl.spi.Join;
import com.github.sparkzxl.web.interceptor.AbstractInnerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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
        LoginUserContextManager loginUserContextManager = SpringContextUtils.getBean(LoginUserContextManager.class);
        LoginUserInfo loginUserInfo = loginUserContextManager.getUser(token);
        RequestLocalContextHolder.setUserId(loginUserInfo.getId());
        RequestLocalContextHolder.setAccount(loginUserInfo.getUsername());
        RequestLocalContextHolder.setName(loginUserInfo.getName());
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
