package org.apollo.data.gateway.domain.service.context;

import java.time.LocalDateTime;

import com.github.sparkzxl.core.util.ArgumentAssert;
import org.apollo.data.gateway.application.service.context.LoginUserContextManager;
import org.apollo.data.gateway.domain.model.vo.system.TenantContextVO;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.springframework.stereotype.Service;

/**
 * 管理会话的租户目录校验与上下文切换。
 *
 * @author zhouxinlei
 * @since 2026-10-20
 * @see LoginUserContextManager
 */
@Service
public class TenantContextService {

    private final LoginUserContextManager loginUsers;

    private final TenantInfoRepository tenants;

    /**
     * 创建租户上下文服务。
     *
     * @param loginUsers 登录会话管理器
     * @param tenants 全局租户目录
     */
    public TenantContextService(LoginUserContextManager loginUsers, TenantInfoRepository tenants) {
        this.loginUsers = loginUsers;
        this.tenants = tenants;
    }

    /**
     * 查询可用租户的展示上下文。
     *
     * @param tenantId 服务端会话中的租户 ID
     * @return 当前租户展示信息
     */
    public TenantContextVO getContext(String tenantId) {
        return context(requireAvailableTenant(tenantId));
    }

    /**
     * 验证目标租户后原子更新会话，不延长登录有效期。
     *
     * @param token 当前已认证 token
     * @param tenantId 目标租户 ID
     * @return 持久化成功后的目标租户信息
     */
    public TenantContextVO changeTenant(String token, String tenantId) {
        TenantInfo tenant = requireAvailableTenant(tenantId);
        loginUsers.changeTenant(token, tenant.getTenantId());
        return context(tenant);
    }

    /**
     * 校验目标或当前租户仍存在、启用且未过期。
     *
     * @param tenantId 待校验的租户 ID
     * @return 可用租户目录记录
     */
    public TenantInfo requireAvailableTenant(String tenantId) {
        TenantInfo tenant = tenants.getByTenantId(tenantId);
        ArgumentAssert.notNull(tenant, "租户不存在");
        ArgumentAssert.isTrue(Boolean.TRUE.equals(tenant.getStatus()), "租户已禁用");
        ArgumentAssert.isTrue(
                tenant.getExpirationDateTime() == null || tenant.getExpirationDateTime().isAfter(LocalDateTime.now()),
                "租户已过期");
        return tenant;
    }

    private TenantContextVO context(TenantInfo tenant) {
        return new TenantContextVO(tenant.getTenantId(), tenant.getName());
    }

}
