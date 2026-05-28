package org.apollo.data.gateway.infrastructure.repository.application;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.sparkzxl.cache.service.CacheService;
import org.apollo.data.gateway.domain.repository.application.EnvironmentVariableRepository;
import org.apollo.data.gateway.infrastructure.entity.application.EnvironmentVariable;
import org.apollo.data.gateway.infrastructure.mapper.EnvironmentVariableMapper;
import org.apollo.gateway.common.constant.CacheKeyDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 应用环境变量 仓储实现类
 * </p>
 *
 * @author zhouxinlei
 * @since 2025-07-02
 */
@Repository
public class EnvironmentVariableRepositoryImpl extends ServiceImpl<EnvironmentVariableMapper, EnvironmentVariable> implements EnvironmentVariableRepository {

    @Autowired
    private CacheService cacheService;

    @Override
    public void deleteByTenantId(String tenantId) {
        List<String> appIds = baseMapper.selectList(new LambdaQueryWrapper<EnvironmentVariable>()
                        .select(EnvironmentVariable::getAppId)
                        .eq(EnvironmentVariable::getTenantId, tenantId))
                .stream()
                .map(EnvironmentVariable::getAppId)
                .distinct()
                .collect(Collectors.toList());
        appIds.forEach(this::clearEnvironmentVariableCache);
        baseMapper.deleteByTenantId(tenantId);
    }

    @Override
    public List<EnvironmentVariable> listByAppId(String appId) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.ENVIRONMENT_VARIABLE, appId);
        Function<String, List<EnvironmentVariable>> loader = k -> baseMapper.selectList(
                new LambdaQueryWrapper<EnvironmentVariable>().eq(EnvironmentVariable::getAppId, appId));
        return cacheService.get(cacheKey, loader);
    }

    @Override
    public void clearEnvironmentVariableCache(String appId) {
        String cacheKey = StrUtil.format(CacheKeyDefinition.ENVIRONMENT_VARIABLE, appId);
        if (cacheService.exists(cacheKey)) {
            cacheService.del(cacheKey);
        }
    }
}
