package org.apollo.data.gateway.domain.repository.system;

import java.util.List;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;

/**
 * <p>
 * 租户短信配置挂载 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 11:46:37
 * @see IService
 */
public interface TenantSmsConfigRepository extends IService<TenantSmsConfig> {

    /**
     * 查询租户已启用的短信配置挂载。
     *
     * @param tenantId 租户ID
     * @return 已启用挂载列表
     */
    List<TenantSmsConfig> listEnabledByTenantId(String tenantId);

}
