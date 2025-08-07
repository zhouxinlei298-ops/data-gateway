package org.apollo.data.gateway.domain.repository.application;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;

/**
 * <p>
 * 应用加密配置 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationCryptoRepository extends IService<ApplicationCrypto> {

    /**
     * 根据应用ID查询应用加密配置
     *
     * @param appId 应用ID
     * @return ApplicationCrypto
     */
    ApplicationCrypto getByAppId(String appId);

    void deleteByTenantId(String tenantId);
}
