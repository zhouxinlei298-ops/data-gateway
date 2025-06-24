package org.apollo.data.gateway.domain.repository.system;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;

/**
 * <p>
 * 租户信息 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface TenantInfoRepository extends IService<TenantInfo> {

    /**
     * 根据租户id查询租户信息
     *
     * @param tenantId 租户id
     * @return TenantInfo
     */
    TenantInfo getByTenantId(String tenantId);

    /**
     * 根据租户id删除租户信息
     *
     * @param tenantId 租户id
     * @return boolean
     */
    boolean deleteByTenantId(String tenantId);

}
