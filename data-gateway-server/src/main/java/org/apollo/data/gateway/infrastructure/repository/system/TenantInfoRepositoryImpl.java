package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.TenantInfoRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantInfo;
import org.apollo.data.gateway.infrastructure.mapper.TenantInfoMapper;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * 租户信息 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-06-09
 */
@Repository
public class TenantInfoRepositoryImpl extends ServiceImpl<TenantInfoMapper, TenantInfo> implements TenantInfoRepository {

    @Override
    public TenantInfo getByTenantId(String tenantId) {
        LambdaQueryWrapper<TenantInfo> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(TenantInfo::getTenantId, tenantId);
        return baseMapper.selectOne(lambdaQueryWrapper);
    }

    @Override
    public boolean deleteByTenantId(String tenantId) {
        return baseMapper.deleteByTenantId(tenantId) > 0;
    }

}
