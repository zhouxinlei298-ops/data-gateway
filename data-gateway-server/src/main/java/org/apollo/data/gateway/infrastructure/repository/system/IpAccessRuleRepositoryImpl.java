package org.apollo.data.gateway.infrastructure.repository.system;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import org.apollo.data.gateway.domain.repository.system.IpAccessRuleRepository;
import org.apollo.data.gateway.infrastructure.entity.system.IpAccessRule;
import org.apollo.data.gateway.infrastructure.framework.cache.HotspotCacheTtl;
import org.apollo.data.gateway.infrastructure.mapper.IpAccessRuleMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;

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

    @Autowired
    private CacheService cacheService;

    @Autowired
    private HotspotCacheTtl hotspotCacheTtl;

    @Override
    public List<IpAccessRule> listByAppId(String appId) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.IP_ACCESS_RULE, appId);
        Function<String, List<IpAccessRule>> loader = k -> baseMapper.listByAppId(appId);
        // 性能优化 T4：热点 key 回填追加 7d±2h TTL 兜底（del 为主、TTL 保底）
        return hotspotCacheTtl.get(cacheService, cacheKey, loader);
    }

    @Override
    public void clearIpAccessRuleCache(String appId) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.IP_ACCESS_RULE, appId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }

    @Override
    public void deleteByTenantId(String tenantId) {
        List<String> appIds = baseMapper.selectList(new LambdaQueryWrapper<IpAccessRule>()
                        .select(IpAccessRule::getAppId)
                        .eq(IpAccessRule::getTenantId, tenantId))
                .stream()
                .map(IpAccessRule::getAppId)
                .distinct()
                .toList();
        appIds.forEach(this::clearIpAccessRuleCache);
        baseMapper.deleteByTenantId(tenantId);
    }
}
