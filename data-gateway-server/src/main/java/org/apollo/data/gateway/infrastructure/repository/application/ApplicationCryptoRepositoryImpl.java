package org.apollo.data.gateway.infrastructure.repository.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.application.ApplicationCryptoRepository;
import org.apollo.data.gateway.infrastructure.entity.application.ApplicationCrypto;
import org.apollo.data.gateway.infrastructure.mapper.ApplicationCryptoMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 应用加密配置 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class ApplicationCryptoRepositoryImpl extends ServiceImpl<ApplicationCryptoMapper, ApplicationCrypto> implements ApplicationCryptoRepository {

    @Override
    public ApplicationCrypto getByAppId(String appId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<ApplicationCrypto>()
                .eq(ApplicationCrypto::getAppId, appId).last("limit 1"));
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
