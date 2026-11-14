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
     * 根据访问密钥与密钥版本精确查询版本化凭据。
     *
     * @param appKey 访问密钥
     * @param keyVersion 密钥版本
     * @return ApplicationSignature
     */
    ApplicationSignature getByAppKeyAndKeyVersion(String appKey, Integer keyVersion);

    /**
     * 查询访问密钥的当前 ACTIVE 凭据。
     *
     * @param appKey 访问密钥
     * @return ApplicationSignature
     */
    ApplicationSignature getActiveByAppKey(String appKey);

    void deleteByTenantId(String tenantId);
}
