package org.apollo.data.gateway.infrastructure.repository.system;

import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.mapper.IpAccessRuleMapper;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * IP访问规则 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-29
 */
@Repository
public class IpAccessRuleRepositoryImpl extends ServiceImpl<IpAccessRuleMapper, IpAccessRule> implements IpAccessRuleRepository {

    @Override
    public List<IpAccessRule> listByAppId(String appId) {
        return baseMapper.listByAppId(appId);
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        baseMapper.deleteByTenantId(tenantId);
    }
}
