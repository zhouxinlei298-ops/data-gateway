package org.apollo.data.gateway.infrastructure.repository.system;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apollo.data.gateway.domain.repository.system.TenantSmsConfigRepository;
import org.apollo.data.gateway.infrastructure.entity.system.TenantSmsConfig;
import org.apollo.data.gateway.infrastructure.mapper.TenantSmsConfigMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * 租户短信配置挂载 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @see ServiceImpl
 * @since 2026-10-20 11:46:37
 */
@Repository
public class TenantSmsConfigRepositoryImpl extends ServiceImpl<TenantSmsConfigMapper, TenantSmsConfig>
        implements TenantSmsConfigRepository {

    /**
     * {@inheritDoc}
     */
    @Override
    public List<TenantSmsConfig> listEnabledByTenantId(String tenantId) {
        return baseMapper.selectEnabledByTenantId(tenantId);
    }

}
