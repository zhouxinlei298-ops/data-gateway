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

    @Override
    public ApplicationSignature getByAppId(String appId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationSignature>().eq(ApplicationSignature::getAppId, appId).last("limit 1"));
    }

    @Override
    public ApplicationSignature getByAppIdForUpdate(String appId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationSignature>()
                .eq(ApplicationSignature::getAppId, appId)
                .last("limit 1 for update"));
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
