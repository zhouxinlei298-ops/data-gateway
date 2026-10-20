package org.apollo.data.gateway.interfaces.controller.oauth;

import com.github.sparkzxl.core.context.RequestLocalContextHolder;
import com.github.sparkzxl.web.annotation.ResponseResult;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.domain.model.vo.system.TenantContextVO;
import org.apollo.data.gateway.domain.service.context.TenantContextService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录会话的租户上下文入口，身份由固定管理面拦截器校验。
 *
 * <p>
 * 所有有效管理用户均可切换到可用租户，不将浏览器租户 Header 作为上下文来源。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see LoginUserContextManager
 */
@ResponseResult
@RestController
@RequestMapping("/oauth")
public class TenantContextController {

    private final TenantContextService tenantContext;

    /**
     * 创建租户上下文控制器。
     *
     * @param tenantContext 服务端租户上下文服务
     */
    public TenantContextController(TenantContextService tenantContext) {
        this.tenantContext = tenantContext;
    }

    /**
     * 获取当前服务端上下文租户；不接受调用方提交的租户参数。
     *
     * @param response 用于禁止缓存会话相关响应
     * @return 当前租户 ID 和名称
     */
    @GetMapping("/context-tenant")
    public TenantContextVO getContextTenant(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return tenantContext.getContext(RequestLocalContextHolder.getTenantId());
    }

    /**
     * 切换当前 token 的选中租户，成功后才返回新上下文。
     *
     * @param request 目标租户
     * @param response 用于禁止缓存会话相关响应
     * @return 已成功持久化的新租户上下文
     */
    @PostMapping("/change-tenant")
    public TenantContextVO changeTenant(@Valid @RequestBody ChangeTenantRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return tenantContext.changeTenant(RequestLocalContextHolder.getToken(), request.tenantId());
    }

    /**
     * 租户切换请求，仅用于表达目标资源，不构成权限凭据。
     *
     * @param tenantId 目标租户 ID
     * @author zhouxinlei
     * @since 2026-10-20
     */
    public record ChangeTenantRequest(@NotBlank String tenantId) {
    }

}
