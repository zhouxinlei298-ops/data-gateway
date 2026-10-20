package org.apollo.data.gateway.domain.model.vo.system;

/**
 * 当前会话租户的展示信息。
 *
 * @param tenantId 服务端选中的租户 ID
 * @param tenantName 租户名称
 * @author zhouxinlei
 * @since 2026-10-20
 * @see org.apollo.data.gateway.domain.service.context.TenantContextService
 */
public record TenantContextVO(String tenantId, String tenantName) {
}
