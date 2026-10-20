package org.apollo.data.gateway.infrastructure.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.TenantSignature;
import org.apollo.data.gateway.infrastructure.mapper.TenantSignatureMapper;
import org.apollo.data.gateway.domain.repository.system.TenantSignatureRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 租户签名 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2026-10-20 21:22:41
 */
@Repository
public class TenantSignatureRepositoryImpl extends ServiceImpl<TenantSignatureMapper, TenantSignature> implements TenantSignatureRepository {

    @Override
    public TenantSignature getByTenantId(String tenantId) {
        return baseMapper.selectByTenantId(tenantId);
    }

    @Override
    public TenantSignature getRawById(Long id) {
        return baseMapper.selectRawById(id);
    }

    @Override
    public boolean restoreById(Long id) {
        return baseMapper.restoreById(id) == 1;
    }

    @Override
    public int countRawByAccessKeyId(String accessKeyId, Long excludeId) {
        return baseMapper.countRawByAccessKeyId(accessKeyId, excludeId);
    }

    @Override
    public int countRawByTenantId(String tenantId, Long excludeId) {
        return baseMapper.countRawByTenantId(tenantId, excludeId);
    }
}
