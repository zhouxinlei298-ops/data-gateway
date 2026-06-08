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
 * 权限校验拦截器，用于在请求处理前提取JWT令牌并解析当前登录用户信息。
 * 继承自AbstractInnerInterceptor，通过SPI机制自动注册。
 * 从请求头中获取AccessToken，解析用户ID、用户名和姓名，存入RequestLocalContextHolder供后续业务使用。
 *
 * @author zhouxinlei
 * @since 2022-04-13 19:32:54
 */
@Join
@Slf4j
public class PreAuthInterceptor extends AbstractInnerInterceptor {

    /**
     * 请求预处理，从请求头中提取JWT令牌并解析登录用户信息存入线程上下文。
     *
     * @param request  HTTP请求对象
     * @param response HTTP响应对象
     * @param handler  当前请求的处理器（Controller方法）
     * @throws Exception 解析令牌或获取用户信息时可能抛出的异常
     */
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

    /**
     * 请求后置处理（当前实现为空操作）。
     *
     * @param request      HTTP请求对象
     * @param response     HTTP响应对象
     * @param handler      当前请求的处理器（Controller方法）
     * @param modelAndView 模型和视图对象
     * @throws Exception 处理过程中可能抛出的异常
     */
    @Override
    public void doPostHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView)
            throws Exception {

    }

    /**
     * 获取拦截器的执行顺序。
     *
     * @return 拦截器优先级，值越小优先级越高，当前返回0表示最高优先级
     */
    @Override
    public int getOrder() {
        return 0;
    }

}
