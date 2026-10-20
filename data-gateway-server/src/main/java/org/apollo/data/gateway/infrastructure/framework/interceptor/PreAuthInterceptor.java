package org.apollo.data.gateway.infrastructure.framework.interceptor;

import java.util.Enumeration;

import com.github.sparkzxl.core.constant.BaseContextConstants;
import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.core.spring.SpringContextUtils;
import com.github.sparkzxl.core.support.LoginExpireException;
import com.github.sparkzxl.spi.Join;
import com.github.sparkzxl.web.interceptor.AbstractInnerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.domain.service.context.TenantContextService;
import org.apollo.data.gateway.infrastructure.entity.common.LoginUserInfo;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.ModelAndView;

/**
 * 管理面统一登录校验与服务端租户上下文恢复，兼容既有 SPI 注册。
 *
 * <p>
 * 当前系统所有有效登录用户均为管理用户；不依据账号名称或请求头授予管理权限。
 *
 * @author zhouxinlei
 * @since 2022-04-13
 * @see LoginUserContextManager
 */
@Join
public class PreAuthInterceptor extends AbstractInnerInterceptor {

    /**
     * 校验当前 token 并覆盖可能由调用方请求头提供的用户审计信息。
     *
     * @param request 当前管理请求
     * @param response 当前响应
     * @param handler 已匹配的 MVC 处理器
     * @throws LoginExpireException 登录无效或缺少可信租户上下文
     */
    @Override
    public void doPreHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUserContextManager loginUserContextManager = SpringContextUtils.getBean(LoginUserContextManager.class);
        TenantContextService tenantContext = SpringContextUtils.getBean(TenantContextService.class);
        Enumeration<String> credentials = request.getHeaders(BaseContextConstants.JWT_TOKEN_HEADER);
        if (credentials == null || !credentials.hasMoreElements()) {
            throw new LoginExpireException();
        }
        String authorization = credentials.nextElement();
        if (credentials.hasMoreElements()) {
            throw new LoginExpireException();
        }
        String token = resolveToken(authorization);
        LoginUserInfo user = loginUserContextManager.getUser(token);
        if (user == null || user.getId() == null || !Boolean.TRUE.equals(user.getStatus())
                || !StringUtils.hasText(user.getTenantId())) {
            throw new LoginExpireException();
        }
        // 切换入口允许从已禁用的旧租户迁出，但目标租户仍由应用服务校验。
        if (!request.getRequestURI().equals(request.getContextPath() + "/oauth/change-tenant")) {
            tenantContext.requireAvailableTenant(user.getTenantId());
        }
        RequestLocalContextHolder.setTenantId(user.getTenantId());
        RequestLocalContextHolder.setToken(token);
        RequestLocalContextHolder.setUserId(user.getId());
        RequestLocalContextHolder.setAccount(user.getUsername());
        RequestLocalContextHolder.setName(user.getName());
    }

    /**
     * 保持 InnerInterceptor 契约；请求清理由外层管理面过滤器统一保证。
     *
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 当前处理器
     * @param modelAndView 当前视图
     */
    @Override
    public void doPostHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
            ModelAndView modelAndView) {
        // 不能在此清理：异常和提前退出不会执行 postHandle，外层 finally 负责完整清理。
    }

    /**
     * 在框架请求头上下文处理之后恢复可信身份与租户。
     *
     * @return SPI 链中的认证执行顺序
     */
    @Override
    public int getOrder() {
        return 0;
    }

    /**
     * 提取 Bearer 凭据，并兼容既有管理客户端直接传入原始 token 的用法。
     *
     * @param authorization Authorization 请求头
     * @return 非空且不含空白字符的 token
     */
    private String resolveToken(String authorization) {
        if (!StringUtils.hasText(authorization)) {
            throw new LoginExpireException();
        }
        String value = authorization.trim();
        String prefix = BaseContextConstants.BEARER_TOKEN;
        String token = value.regionMatches(true, 0, prefix, 0, prefix.length())
                ? value.substring(prefix.length()).trim() : value;
        if (!StringUtils.hasText(token) || token.equalsIgnoreCase("Bearer")
                || token.chars().anyMatch(Character::isWhitespace)) {
            throw new LoginExpireException();
        }
        return token;
    }

}
