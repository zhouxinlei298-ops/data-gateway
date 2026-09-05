package org.apollo.data.gateway.domain.repository.application;

import com.baomidou.mybatisplus.extension.service.IService;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;

/**
 * <p>
 * 应用签名配置 仓储类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
public interface ApplicationSignatureRepository extends IService<ApplicationSignature> {

    /**
     * 根据应用ID查询应用签名配置
     *
     * @param appId 应用ID
     * @return ApplicationSignature
     */
    ApplicationSignature getByAppId(String appId);

    /**
     * 以行锁方式查询应用签名配置，用于串行化密钥轮换。
     *
     * @param appId 应用ID
     * @return 应用签名配置
     */
    ApplicationSignature getByAppIdForUpdate(String appId);

    void deleteByTenantId(String tenantId);
}
