package org.apollo.data.gateway.infrastructure.repository.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.application.ApplicationSignatureRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationSignature;
import org.apollo.data.gateway.infrastructure.mapper.ApplicationSignatureMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 应用签名配置 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApplicationSignatureRepositoryImpl extends ServiceImpl<ApplicationSignatureMapper, ApplicationSignature> implements ApplicationSignatureRepository {

    /** {@inheritDoc} */
    @Override
    public ApplicationSignature getByAppId(String appId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationSignature>().eq(ApplicationSignature::getAppId, appId).last("limit 1"));
    }

    @Override
    /** {@inheritDoc} */
    public ApplicationSignature getByAppKeyAndKeyVersion(String appKey, Integer keyVersion) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationSignature>()
            .eq(ApplicationSignature::getAppKey, appKey)
            .eq(ApplicationSignature::getKeyVersion, keyVersion)
            .last("limit 1"));
    }

    @Override
    /** {@inheritDoc} */
    public ApplicationSignature getActiveByAppKey(String appKey) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationSignature>()
            .eq(ApplicationSignature::getAppKey, appKey)
            .eq(ApplicationSignature::getCredentialState, "ACTIVE")
            .eq(ApplicationSignature::getEnabled, true)
            .last("limit 1"));
    }

    @Override
    /** {@inheritDoc} */
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
